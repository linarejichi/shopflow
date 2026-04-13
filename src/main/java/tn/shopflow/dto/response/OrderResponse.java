package tn.shopflow.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import tn.shopflow.enums.OrderStatus;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderResponse {
    private Long id;
    private String numeroCommande;
    private OrderStatus statut;
    private String adresseLivraison;
    private Double sousTotal;
    private Double fraisLivraison;
    private Double totalTtc;
    private LocalDateTime dateCommande;
    private boolean isNew;
    private List<OrderItemResponse> items;
    private String customerName;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OrderItemResponse {
        private Long id;
        private Long productId;
        private String productNom;
        private String productImage;
        private Integer quantite;
        private Double prixUnitaire;
        private Double sousTotal;
        private String variantInfo;
    }
}