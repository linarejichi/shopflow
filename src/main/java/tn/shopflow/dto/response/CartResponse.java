package tn.shopflow.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartResponse {
    private Long id;
    private List<CartItemResponse> items;
    private Double sousTotal;
    private Double remise;
    private Double fraisLivraison;
    private Double totalTtc;
    private String couponCode;
    private String couponType;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CartItemResponse {
        private Long id;
        private Long productId;
        private String productNom;
        private String productImage;
        private Double prixUnitaire;
        private Integer quantite;
        private Double sousTotal;
        private Long variantId;
        private String variantInfo;
        private Integer stockDisponible;
    }
}