package tn.shopflow.entity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "product_variants")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductVariant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false)
    private String attribut; // ex: "Taille", "Couleur"

    @Column(nullable = false)
    private String valeur;   // ex: "M", "Rouge"

    @Column(name = "stock_supplementaire")
    @Builder.Default
    private Integer stockSupplementaire = 0;

    @Column(name = "prix_delta")
    @Builder.Default
    private Double prixDelta = 0.0;
}