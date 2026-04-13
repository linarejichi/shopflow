package tn.shopflow.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.shopflow.dto.request.OrderRequest;
import tn.shopflow.dto.response.OrderResponse;
import tn.shopflow.entity.*;
import tn.shopflow.enums.CouponType;
import tn.shopflow.enums.OrderStatus;
import tn.shopflow.exception.BusinessException;
import tn.shopflow.exception.ResourceNotFoundException;
import tn.shopflow.repository.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Random;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final OrderRepository orderRepository;
    private final CartService cartService;
    private final CartRepository cartRepository;
    private final AddressRepository addressRepository;
    private final ProductRepository productRepository;
    private final CouponRepository couponRepository;
    private final UserRepository userRepository;

    @Transactional
    public OrderResponse createOrder(OrderRequest request, String email) {
        User customer = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé"));

        Cart cart = cartRepository.findByCustomerId(customer.getId())
                .orElseThrow(() -> new BusinessException("Panier introuvable"));

        if (cart.getItems().isEmpty()) {
            throw new BusinessException("Votre panier est vide");
        }

        Address address = addressRepository.findById(request.getAddressId())
                .orElseThrow(() -> new ResourceNotFoundException("Adresse non trouvée"));

        if (!address.getUser().getId().equals(customer.getId())) {
            throw new BusinessException("Cette adresse ne vous appartient pas");
        }

        // Vérification stock finale pour chaque article
        for (CartItem item : cart.getItems()) {
            Product product = item.getProduct();
            if (!product.isActif()) {
                throw new BusinessException("Le produit '" + product.getNom() + "' n'est plus disponible");
            }
            if (product.getStock() < item.getQuantite()) {
                throw new BusinessException("Stock insuffisant pour '" + product.getNom()
                        + "'. Disponible : " + product.getStock());
            }
        }

        // Calcul des totaux
        double sousTotal = cart.getItems().stream()
                .mapToDouble(item -> {
                    double prix = item.getProduct().getPrixPromo() != null
                            ? item.getProduct().getPrixPromo() : item.getProduct().getPrix();
                    return prix * item.getQuantite();
                }).sum();

        double remise = 0.0;
        if (cart.getCoupon() != null) {
            Coupon coupon = cart.getCoupon();
            remise = CouponType.PERCENT.equals(coupon.getType())
                    ? sousTotal * (coupon.getValeur() / 100)
                    : coupon.getValeur();
            remise = Math.min(remise, sousTotal);
            // Incrémenter l'usage du coupon
            coupon.setUsagesActuels(coupon.getUsagesActuels() + 1);
            couponRepository.save(coupon);
        }

        double fraisLivraison = (sousTotal - remise) >= 100.0 ? 0.0 : 7.0;
        double totalTtc = sousTotal - remise + fraisLivraison;

        // Générer numéro de commande unique
        String numeroCommande = generateOrderNumber();

        // Snapshot adresse
        String adresseSnapshot = address.getRue() + ", " + address.getVille()
                + " " + address.getCodePostal() + ", " + address.getPays();

        Order order = Order.builder()
                .customer(customer)
                .statut(OrderStatus.PENDING)
                .numeroCommande(numeroCommande)
                .adresseLivraison(adresseSnapshot)
                .sousTotal(sousTotal)
                .fraisLivraison(fraisLivraison)
                .totalTtc(totalTtc)
                .isNew(true)
                .build();

        // Créer les OrderItems et décrémenter le stock
        for (CartItem cartItem : cart.getItems()) {
            Product product = cartItem.getProduct();
            double prix = product.getPrixPromo() != null ? product.getPrixPromo() : product.getPrix();

            OrderItem orderItem = OrderItem.builder()
                    .order(order)
                    .product(product)
                    .variant(cartItem.getVariant())
                    .quantite(cartItem.getQuantite())
                    .prixUnitaire(prix)
                    .build();
            order.getItems().add(orderItem);

            // Décrémenter le stock
            product.setStock(product.getStock() - cartItem.getQuantite());
            product.setTotalVentes(product.getTotalVentes() + cartItem.getQuantite());
            productRepository.save(product);
        }

        Order savedOrder = orderRepository.save(order);

        // Vider le panier
        cart.getItems().clear();
        cart.setCoupon(null);
        cartRepository.save(cart);

        log.info("Commande créée : {} pour {}", numeroCommande, email);

        return toResponse(savedOrder);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long id, String email) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Commande non trouvée"));

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé"));

        // Vérification accès
        boolean isOwner = order.getCustomer().getId().equals(user.getId());
        boolean isAdmin = user.getRole().name().equals("ADMIN");
        boolean isSeller = order.getItems().stream()
                .anyMatch(i -> i.getProduct().getSeller().getId().equals(user.getId()));

        if (!isOwner && !isAdmin && !isSeller) {
            throw new BusinessException("Accès refusé à cette commande");
        }

        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> getMyOrders(String email, int page, int size) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé"));
        Pageable pageable = PageRequest.of(page, size);
        return orderRepository.findByCustomerIdOrderByDateCommandeDesc(user.getId(), pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> getAllOrders(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return orderRepository.findAll(pageable).map(this::toResponse);
    }

    @Transactional
    public OrderResponse updateStatus(Long id, OrderStatus newStatus, String email) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Commande non trouvée"));

        validateStatusTransition(order.getStatut(), newStatus);
        order.setNew(false);
        order.setStatut(newStatus);

        return toResponse(orderRepository.save(order));
    }

    @Transactional
    public OrderResponse cancelOrder(Long id, String email) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Commande non trouvée"));

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé"));

        if (!order.getCustomer().getId().equals(user.getId())) {
            throw new BusinessException("Vous ne pouvez annuler que vos propres commandes");
        }

        if (!OrderStatus.PENDING.equals(order.getStatut()) && !OrderStatus.PAID.equals(order.getStatut())) {
            throw new BusinessException("La commande ne peut être annulée qu'aux statuts PENDING ou PAID. Statut actuel : " + order.getStatut());
        }

        // Remboursement du stock
        for (OrderItem item : order.getItems()) {
            Product product = item.getProduct();
            product.setStock(product.getStock() + item.getQuantite());
            product.setTotalVentes(Math.max(0, product.getTotalVentes() - item.getQuantite()));
            productRepository.save(product);
        }

        OrderStatus finalStatus = OrderStatus.PAID.equals(order.getStatut())
                ? OrderStatus.REFUNDED : OrderStatus.CANCELLED;
        order.setStatut(finalStatus);

        log.info("Commande {} annulée → statut : {}", order.getNumeroCommande(), finalStatus);
        return toResponse(orderRepository.save(order));
    }

    // --- Helpers ---
    private String generateOrderNumber() {
        String year = String.valueOf(LocalDateTime.now().getYear());
        String random = String.format("%05d", new Random().nextInt(99999));
        return "ORD-" + year + "-" + random;
    }

    private void validateStatusTransition(OrderStatus current, OrderStatus next) {
        boolean valid = switch (current) {
            case PENDING -> next == OrderStatus.PAID || next == OrderStatus.CANCELLED;
            case PAID -> next == OrderStatus.PROCESSING || next == OrderStatus.REFUNDED;
            case PROCESSING -> next == OrderStatus.SHIPPED;
            case SHIPPED -> next == OrderStatus.DELIVERED;
            default -> false;
        };
        if (!valid) {
            throw new BusinessException("Transition invalide : " + current + " → " + next);
        }
    }

    public OrderResponse toResponse(Order o) {
        List<OrderResponse.OrderItemResponse> items = o.getItems().stream()
                .map(item -> {
                    String image = item.getProduct().getImages().isEmpty()
                            ? null : item.getProduct().getImages().get(0);
                    String variantInfo = item.getVariant() != null
                            ? item.getVariant().getAttribut() + ": " + item.getVariant().getValeur() : null;
                    return OrderResponse.OrderItemResponse.builder()
                            .id(item.getId())
                            .productId(item.getProduct().getId())
                            .productNom(item.getProduct().getNom())
                            .productImage(image)
                            .quantite(item.getQuantite())
                            .prixUnitaire(item.getPrixUnitaire())
                            .sousTotal(item.getPrixUnitaire() * item.getQuantite())
                            .variantInfo(variantInfo)
                            .build();
                }).toList();

        return OrderResponse.builder()
                .id(o.getId())
                .numeroCommande(o.getNumeroCommande())
                .statut(o.getStatut())
                .adresseLivraison(o.getAdresseLivraison())
                .sousTotal(o.getSousTotal())
                .fraisLivraison(o.getFraisLivraison())
                .totalTtc(o.getTotalTtc())
                .dateCommande(o.getDateCommande())
                .isNew(o.isNew())
                .items(items)
                .customerName(o.getCustomer().getPrenom() + " " + o.getCustomer().getNom())
                .build();
    }
}