package tn.shopflow.repository;


import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import tn.shopflow.entity.Order;
import tn.shopflow.enums.OrderStatus;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    Page<Order> findByCustomerIdOrderByDateCommandeDesc(Long customerId, Pageable pageable);

    Optional<Order> findByNumeroCommande(String numeroCommande);

    List<Order> findByStatut(OrderStatus statut);

    @Query("SELECT DISTINCT o FROM Order o JOIN o.items oi WHERE oi.product.seller.id = :sellerId ORDER BY o.dateCommande DESC")
    Page<Order> findOrdersBySellerId(@Param("sellerId") Long sellerId, Pageable pageable);

    @Query("SELECT COALESCE(SUM(o.totalTtc), 0.0) FROM Order o WHERE o.statut NOT IN ('CANCELLED', 'REFUNDED')")
    Double calculateGlobalRevenue();

    @Query("SELECT COALESCE(SUM(oi.prixUnitaire * oi.quantite), 0.0) FROM OrderItem oi " +
            "WHERE oi.product.seller.id = :sellerId AND oi.order.statut NOT IN ('CANCELLED', 'REFUNDED')")
    Double calculateSellerRevenue(@Param("sellerId") Long sellerId);

    List<Order> findTop10ByOrderByDateCommandeDesc();

    @Query("SELECT COUNT(DISTINCT o) FROM Order o JOIN o.items oi WHERE oi.product.seller.id = :sellerId AND o.statut = 'PENDING'")
    Long countPendingOrdersBySeller(@Param("sellerId") Long sellerId);

    // --- CETTE MÉTHODE CORRIGE L'ERREUR DANS REVIEWSERVICE ---
    @Query("SELECT COUNT(oi) > 0 FROM OrderItem oi WHERE oi.order.customer.id = :customerId " +
            "AND oi.product.id = :productId AND oi.order.statut NOT IN ('CANCELLED', 'REFUNDED')")
    boolean hasCustomerPurchasedProduct(@Param("customerId") Long customerId, @Param("productId") Long productId);

    // On garde celle-ci au cas où elle est utilisée ailleurs
    @Query("SELECT COUNT(oi) > 0 FROM OrderItem oi WHERE oi.order.customer.id = :customerId " +
            "AND oi.product.id = :productId AND oi.order.statut NOT IN ('CANCELLED', 'REFUNDED')")
    boolean hasCustomerBoughtProduct(@Param("customerId") Long customerId, @Param("productId") Long productId);
}