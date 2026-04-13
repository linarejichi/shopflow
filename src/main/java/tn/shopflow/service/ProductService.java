package tn.shopflow.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.shopflow.dto.request.ProductRequest;
import tn.shopflow.dto.response.CategoryResponse;
import tn.shopflow.dto.response.ProductResponse;
import tn.shopflow.entity.Category;
import tn.shopflow.entity.Product;
import tn.shopflow.entity.User;
import tn.shopflow.enums.Role;
import tn.shopflow.exception.BusinessException;
import tn.shopflow.exception.ResourceNotFoundException;
import tn.shopflow.repository.CategoryRepository;
import tn.shopflow.repository.ProductRepository;
import tn.shopflow.repository.ReviewRepository;
import tn.shopflow.repository.UserRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ReviewRepository reviewRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public Page<ProductResponse> getProducts(Long categoryId, Double minPrix, Double maxPrix,
                                             Long sellerId, Boolean promo, int page, int size, String sortBy) {
        Sort sort = switch (sortBy != null ? sortBy : "dateCreation") {
            case "prix_asc" -> Sort.by("prix").ascending();
            case "prix_desc" -> Sort.by("prix").descending();
            case "popularite" -> Sort.by("totalVentes").descending();
            default -> Sort.by("dateCreation").descending();
        };
        Pageable pageable = PageRequest.of(page, size, sort);
        return productRepository
                .findWithFilters(categoryId, minPrix, maxPrix, sellerId, promo, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produit non trouvé avec l'id : " + id));
        return toResponse(product);
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> searchProducts(String q, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return productRepository.searchFullText(q, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getTopSelling() {
        Pageable pageable = PageRequest.of(0, 10);
        return productRepository.findTopSelling(pageable)
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public ProductResponse createProduct(ProductRequest request, String sellerEmail) {
        User seller = userRepository.findByEmail(sellerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Vendeur non trouvé"));

        List<Category> categories = request.getCategorieIds() != null
                ? categoryRepository.findAllById(request.getCategorieIds())
                : List.of();

        Product product = Product.builder()
                .seller(seller)
                .nom(request.getNom())
                .description(request.getDescription())
                .prix(request.getPrix())
                .prixPromo(request.getPrixPromo())
                .stock(request.getStock())
                .images(request.getImages() != null ? request.getImages() : List.of())
                .categories(categories)
                .actif(true)
                .build();

        return toResponse(productRepository.save(product));
    }

    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request, String userEmail) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produit non trouvé"));

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé"));

        // Seul le vendeur propriétaire ou un admin peut modifier
        if (!product.getSeller().getId().equals(user.getId()) && !Role.ADMIN.equals(user.getRole())) {
            throw new AccessDeniedException("Vous n'êtes pas autorisé à modifier ce produit");
        }

        product.setNom(request.getNom());
        product.setDescription(request.getDescription());
        product.setPrix(request.getPrix());
        product.setPrixPromo(request.getPrixPromo());
        product.setStock(request.getStock());

        if (request.getImages() != null) product.setImages(request.getImages());

        if (request.getCategorieIds() != null) {
            product.setCategories(categoryRepository.findAllById(request.getCategorieIds()));
        }

        return toResponse(productRepository.save(product));
    }

    @Transactional
    public void deleteProduct(Long id, String userEmail) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produit non trouvé"));

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé"));

        if (!product.getSeller().getId().equals(user.getId()) && !Role.ADMIN.equals(user.getRole())) {
            throw new AccessDeniedException("Accès refusé");
        }

        // Soft delete
        product.setActif(false);
        productRepository.save(product);
    }

    // --- Mapping Entity -> DTO ---
    public ProductResponse toResponse(Product p) {
        Double noteMoyenne = reviewRepository.calculateAverageRating(p.getId());
        long totalAvis = reviewRepository.countByProductIdAndApprouveTrue(p.getId());

        List<CategoryResponse> categories = p.getCategories().stream()
                .map(c -> CategoryResponse.builder()
                        .id(c.getId())
                        .nom(c.getNom())
                        .description(c.getDescription())
                        .build())
                .toList();

        List<ProductResponse.VariantResponse> variants = p.getVariants().stream()
                .map(v -> ProductResponse.VariantResponse.builder()
                        .id(v.getId())
                        .attribut(v.getAttribut())
                        .valeur(v.getValeur())
                        .stockSupplementaire(v.getStockSupplementaire())
                        .prixDelta(v.getPrixDelta())
                        .build())
                .toList();

        return ProductResponse.builder()
                .id(p.getId())
                .nom(p.getNom())
                .description(p.getDescription())
                .prix(p.getPrix())
                .prixPromo(p.getPrixPromo())
                .stock(p.getStock())
                .actif(p.isActif())
                .dateCreation(p.getDateCreation())
                .images(p.getImages())
                .categories(categories)
                .variants(variants)
                .noteMoyenne(noteMoyenne != null ? Math.round(noteMoyenne * 10.0) / 10.0 : 0.0)
                .totalAvis((int) totalAvis)
                .totalVentes(p.getTotalVentes())
                .sellerName(p.getSeller().getPrenom() + " " + p.getSeller().getNom())
                .sellerId(p.getSeller().getId())
                .build();
    }
}