package tn.shopflow.repository;


import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.shopflow.entity.Product;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {

    // Recherche full-text
    @Query("SELECT p FROM Product p WHERE p.actif = true AND " +
            "(LOWER(p.nom) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
            "LOWER(p.description) LIKE LOWER(CONCAT('%', :q, '%')))")
    Page<Product> searchFullText(@Param("q") String q, Pageable pageable);

    // Filtres combinés
    @Query("SELECT DISTINCT p FROM Product p LEFT JOIN p.categories c WHERE p.actif = true " +
            "AND (:categoryId IS NULL OR c.id = :categoryId) " +
            "AND (:minPrix IS NULL OR p.prix >= :minPrix) " +
            "AND (:maxPrix IS NULL OR p.prix <= :maxPrix) " +
            "AND (:sellerId IS NULL OR p.seller.id = :sellerId) " +
            "AND (:promo IS NULL OR (:promo = true AND p.prixPromo IS NOT NULL))")
    Page<Product> findWithFilters(
            @Param("categoryId") Long categoryId,
            @Param("minPrix") Double minPrix,
            @Param("maxPrix") Double maxPrix,
            @Param("sellerId") Long sellerId,
            @Param("promo") Boolean promo,
            Pageable pageable);

    // Top ventes
    @Query("SELECT p FROM Product p WHERE p.actif = true ORDER BY p.totalVentes DESC")
    List<Product> findTopSelling(Pageable pageable);

    // Produits par vendeur
    Page<Product> findBySellerIdAndActif(Long sellerId, boolean actif, Pageable pageable);

    // Stock faible (alerte)
    @Query("SELECT p FROM Product p WHERE p.seller.id = :sellerId AND p.stock <= :threshold AND p.actif = true")
    List<Product> findLowStock(@Param("sellerId") Long sellerId, @Param("threshold") int threshold);
}