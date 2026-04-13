package tn.shopflow.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class OrderRequest {

    @NotNull(message = "L'ID de l'adresse de livraison est obligatoire")
    private Long addressId;

    private String couponCode;
}