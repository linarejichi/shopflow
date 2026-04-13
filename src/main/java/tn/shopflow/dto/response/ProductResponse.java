package tn.shopflow.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductResponse {
    private Long id;
    private String nom;
    private String description;
    private Double prix;
    private Double prixPromo;
    private Integer stock;
    private boolean actif;
    private LocalDateTime dateCreation;
    private List<String> images;
    private List<CategoryResponse> categories;
    private List<VariantResponse> variants;
    private Double noteMoyenne;
    private Integer totalAvis;
    private Integer totalVentes;
    private String sellerName;
    private Long sellerId;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VariantResponse {
        private Long id;
        private String attribut;
        private String valeur;
        private Integer stockSupplementaire;
        private Double prixDelta;
    }
}