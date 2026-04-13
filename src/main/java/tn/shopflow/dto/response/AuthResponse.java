package tn.shopflow.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import tn.shopflow.enums.Role;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {
    private String access_token;
    private String refresh_token;
    private String tokenType;
    private Role role;
    private String email;
    private String prenom;
    private String nom;

}