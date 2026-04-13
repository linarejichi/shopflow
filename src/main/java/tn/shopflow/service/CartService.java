package tn.shopflow.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.shopflow.dto.request.CartItemRequest;
import tn.shopflow.dto.response.CartResponse;
import tn.shopflow.entity.*;
import tn.shopflow.exception.BusinessException;
import tn.shopflow.exception.ResourceNotFoundException;
import tn.shopflow.repository.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CartService {

    private static final BigDecimal FRAIS_LIVRAISON = new BigDecimal("7.00");
    private static final BigDecimal LIVRAISON_GRATUITE_SEUIL = new BigDecimal("100.00");

    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final CouponRepository couponRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public CartResponse getCart(String email) {
        Cart cart = getOrCreateCart(email);
        return toResponse(cart);
    }

    @Transactional
    public CartResponse addItem(String email, CartItemRequest request) {
        Cart cart = getOrCreateCart(email);
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Produit", request.getProductId()));

        if (!product.isActif()) throw new BusinessException("Ce produit n'est plus disponible.");

        int stockDisponible = product.getStock();
        if (stockDisponible < request.getQuantite()) {
            throw new BusinessException("Stock insuffisant. Disponible: " + stockDisponible);
        }

        CartItem existingItem = cart.getItems().stream()
                .filter(i -> i.getProduct().getId().equals(request.getProductId())
                        && (request.getVariantId() == null || (i.getVariant() != null && i.getVariant().getId().equals(request.getVariantId()))))
                .findFirst().orElse(null);

        if (existingItem != null) {
            int newQty = existingItem.getQuantite() + request.getQuantite();
            if (newQty > stockDisponible) throw new BusinessException("Stock insuffisant.");
            existingItem.setQuantite(newQty);
        } else {
            CartItem item = CartItem.builder()
                    .cart(cart)
                    .product(product)
                    .quantite(request.getQuantite())
                    .build();
            cart.getItems().add(item);
        }

        return toResponse(cartRepository.save(cart));
    }

    @Transactional
    public CartResponse updateItem(String email, Long itemId, Integer quantite) {
        Cart cart = getOrCreateCart(email);
        CartItem item = cart.getItems().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Article de panier", itemId));

        if (quantite <= 0) {
            cart.getItems().remove(item);
        } else {
            int stock = item.getProduct().getStock();
            if (quantite > stock) throw new BusinessException("Stock insuffisant. Disponible: " + stock);
            item.setQuantite(quantite);
        }

        return toResponse(cartRepository.save(cart));
    }

    @Transactional
    public CartResponse removeItem(String email, Long itemId) {
        Cart cart = getOrCreateCart(email);
        cart.getItems().removeIf(i -> i.getId().equals(itemId));
        return toResponse(cartRepository.save(cart));
    }

    @Transactional
    public CartResponse applyCoupon(String email, String code) {
        Cart cart = getOrCreateCart(email);
        Coupon coupon = couponRepository.findByCodeAndActifTrue(code)
                .orElseThrow(() -> new BusinessException("Code promo invalide ou expiré."));

        if (!coupon.isActif()) throw new BusinessException("Ce code promo n'est plus valide.");

        cart.setCoupon(coupon);
        return toResponse(cartRepository.save(cart));
    }

    @Transactional
    public CartResponse removeCoupon(String email) {
        Cart cart = getOrCreateCart(email);
        cart.setCoupon(null);
        return toResponse(cartRepository.save(cart));
    }

    @Transactional
    public void clearCart(Cart cart) {
        cart.getItems().clear();
        cart.setCoupon(null);
        cartRepository.save(cart);
    }

    public Cart getOrCreateCart(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BusinessException("Utilisateur introuvable"));

        return cartRepository.findByCustomerId(user.getId())
                .orElseGet(() -> {
                    Cart c = Cart.builder().customer(user).build();
                    return cartRepository.save(c);
                });
    }

    private CartResponse toResponse(Cart cart) {
        BigDecimal sousTotalBD = cart.getItems().stream()
                .map(i -> {
                    BigDecimal prix = BigDecimal.valueOf(i.getProduct().getPrixPromo() != null
                            ? i.getProduct().getPrixPromo()
                            : i.getProduct().getPrix());
                    return prix.multiply(BigDecimal.valueOf(i.getQuantite()));
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal remiseBD = BigDecimal.ZERO;
        String couponCode = null;

        if (cart.getCoupon() != null) {
            Coupon c = cart.getCoupon();
            couponCode = c.getCode();
            BigDecimal valeurCoupon = BigDecimal.valueOf(c.getValeur());
            remiseBD = switch (c.getType()) {
                case PERCENT -> sousTotalBD.multiply(valeurCoupon).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                case FIXED   -> valeurCoupon.min(sousTotalBD);
            };
        }

        BigDecimal apresRemise = sousTotalBD.subtract(remiseBD);
        BigDecimal fraisBD = apresRemise.compareTo(LIVRAISON_GRATUITE_SEUIL) >= 0 ? BigDecimal.ZERO : FRAIS_LIVRAISON;
        BigDecimal totalTTDBD = apresRemise.add(fraisBD);

        List<CartResponse.CartItemResponse> responseItems = cart.getItems().stream()
                .map(i -> {
                    Double prixDouble = i.getProduct().getPrixPromo() != null
                            ? i.getProduct().getPrixPromo()
                            : i.getProduct().getPrix();

                    String image = i.getProduct().getImages() != null && !i.getProduct().getImages().isEmpty()
                            ? i.getProduct().getImages().get(0) : null;

                    return CartResponse.CartItemResponse.builder()
                            .id(i.getId())
                            .productId(i.getProduct().getId())
                            .productNom(i.getProduct().getNom())
                            .productImage(image)
                            .prixUnitaire(prixDouble)
                            .quantite(i.getQuantite())
                            .variantId(i.getVariant() != null ? i.getVariant().getId() : null)
                            // CORRECTION : suppression de variantLabel s'il n'existe pas dans ton DTO
                            .build();
                })
                .collect(Collectors.toList());

        return CartResponse.builder()
                .id(cart.getId())
                .items(responseItems)
                // CORRECTION : Conversion .doubleValue() car ton DTO attend des Doubles
                .sousTotal(sousTotalBD.doubleValue())
                .remise(remiseBD.doubleValue())
                .fraisLivraison(fraisBD.doubleValue())
                .totalTtc(totalTTDBD.doubleValue())
                .couponCode(couponCode)
                .build();
    }
}