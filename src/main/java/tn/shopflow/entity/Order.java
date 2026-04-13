package tn.shopflow.entity;

import jakarta.persistence.*;
import lombok.*;
import tn.shopflow.enums.OrderStatus;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(exclude = "items")
@ToString(exclude = "items")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private User customer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private OrderStatus statut = OrderStatus.PENDING;

    @Column(name = "numero_commande", unique = true, nullable = false)
    private String numeroCommande;

    // Adresse de livraison (snapshot au moment de la commande)
    @Column(name = "adresse_livraison", nullable = false)
    private String adresseLivraison;

    @Column(name = "sous_total", nullable = false)
    private Double sousTotal;

    @Column(name = "frais_livraison", nullable = false)
    @Builder.Default
    private Double fraisLivraison = 7.0;

    @Column(name = "total_ttc", nullable = false)
    private Double totalTtc;

    @Column(name = "date_commande", nullable = false, updatable = false)
    private LocalDateTime dateCommande;

    @Column(name = "is_new")
    @Builder.Default
    private boolean isNew = true;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<OrderItem> items = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        dateCommande = LocalDateTime.now();
    }


}