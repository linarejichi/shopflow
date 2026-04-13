package tn.shopflow.entity;

import jakarta.persistence.*;
import lombok.*;
import tn.shopflow.enums.CouponType;

import java.time.LocalDateTime;

@Entity
@Table(name = "coupons")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Coupon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CouponType type;

    @Column(nullable = false)
    private Double valeur;

    @Column(name = "date_expiration")
    private LocalDateTime dateExpiration;

    @Column(name = "usages_max")
    private Integer usagesMax;

    @Column(name = "usages_actuels")
    @Builder.Default
    private Integer usagesActuels = 0;

    @Builder.Default
    private boolean actif = true;
}