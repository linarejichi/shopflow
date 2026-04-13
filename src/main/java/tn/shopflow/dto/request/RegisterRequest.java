package tn.shopflow.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import tn.shopflow.enums.Role;

/**
 * DTO pour la requête d'inscription harmonisé.
 */
@Data
public class RegisterRequest {

    @NotBlank(message = "Le prénom est obligatoire")
    private String prenom;

    @NotBlank(message = "Le nom est obligatoire")
    private String nom;

    @Email(message = "Email invalide")
    @NotBlank(message = "L'email est obligatoire")
    private String email;

    @NotBlank(message = "Le mot de passe est obligatoire")
    @Size(min = 8, message = "Le mot de passe doit contenir au moins 8 caractères")
    private String password; // Changé ici pour être cohérent avec LoginRequest

    private Role role = Role.CUSTOMER;

    // Champs spécifiques aux vendeurs (Sellers)
    private String nomBoutique;
    private String descriptionBoutique;
    private String logo;
}