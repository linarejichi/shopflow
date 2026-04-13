package tn.shopflow.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * Entité stockant les informations spécifiques aux vendeurs.
 */
@Entity
@Table(name = "seller_profiles")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SellerProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "nom_boutique", nullable = false)
    private String nomBoutique;

    @Column(name = "description_boutique", columnDefinition = "TEXT")
    private String descriptionBoutique; // Harmonisé avec RegisterRequest

    private String logo;

    @Column(name = "site_web")
    private String siteWeb;

    @Column(name = "telephone_pro")
    private String telephonePro;

    @Column(nullable = false)
    @Builder.Default
    private Double note = 5.0; // Ajouté pour correspondre à AuthService
}