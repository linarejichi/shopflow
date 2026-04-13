package tn.shopflow.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CartItemRequest {

    @NotNull(message = "L'ID du produit est obligatoire")
    private Long productId;

    private Long variantId;

    @NotNull
    @Min(value = 1, message = "La quantité doit être au moins 1")
    private Integer quantite;
}