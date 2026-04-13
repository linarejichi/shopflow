package tn.shopflow.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.shopflow.dto.request.LoginRequest;
import tn.shopflow.dto.request.RegisterRequest;
import tn.shopflow.dto.response.AuthResponse;
import tn.shopflow.entity.Cart;
import tn.shopflow.entity.User;
import tn.shopflow.enums.Role;
import tn.shopflow.repository.CartRepository;
import tn.shopflow.repository.UserRepository;
import tn.shopflow.security.JwtService;

/**
 * Service gérant la logique d'authentification et d'inscription.
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final CartRepository cartRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    /**
     * Inscrit un nouvel utilisateur (Client ou Vendeur).
     */
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        // 1. Création de l'entité User de base
        var user = User.builder()
                .prenom(request.getPrenom())
                .nom(request.getNom())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(request.getRole() != null ? request.getRole() : Role.CUSTOMER)
                .actif(true)
                .build();

        // 2. Gestion spécifique si c'est un vendeur
        if (user.getRole() == Role.SELLER) {
            user.setNomBoutique(request.getNomBoutique());
            user.setDescriptionBoutique(request.getDescriptionBoutique());
            user.setLogo(request.getLogo());
        }

        // 3. Sauvegarde de l'utilisateur
        var savedUser = userRepository.save(user);

        // 4. Initialisation d'un panier vide si c'est un client
        if (savedUser.getRole() == Role.CUSTOMER) {
            var cart = Cart.builder()
                    .customer(savedUser)
                    .build();
            cartRepository.save(cart);
        }

        // 5. Génération des tokens
        var jwtToken = jwtService.generateToken(savedUser);
        var refreshToken = jwtService.generateRefreshToken(savedUser);

        return AuthResponse.builder()
                .access_token(jwtToken)
                .refresh_token(refreshToken)
                .tokenType("Bearer")
                .role(savedUser.getRole())
                .email(savedUser.getEmail())
                .prenom(savedUser.getPrenom())
                .nom(savedUser.getNom())
                .build();
    }

    /**
     * Connecte un utilisateur existant.
     */
    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );

        var user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé après authentification"));

        var jwtToken = jwtService.generateToken(user);
        var refreshToken = jwtService.generateRefreshToken(user);

        return AuthResponse.builder()
                .access_token(jwtToken)
                .refresh_token(refreshToken)
                .tokenType("Bearer")
                .role(user.getRole())
                .email(user.getEmail())
                .prenom(user.getPrenom())
                .nom(user.getNom())
                .build();
    }

    /**
     * Rafraîchit le token d'accès à partir d'un refresh token valide.
     */
    public AuthResponse refreshToken(String refreshToken) {
        final String userEmail = jwtService.extractUsername(refreshToken);
        if (userEmail != null) {
            var user = userRepository.findByEmail(userEmail)
                    .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé"));

            if (jwtService.isTokenValid(refreshToken, user)) {
                var accessToken = jwtService.generateToken(user);
                return AuthResponse.builder()
                        .access_token(accessToken)
                        .refresh_token(refreshToken)
                        .tokenType("Bearer")
                        .role(user.getRole())
                        .email(user.getEmail())
                        .prenom(user.getPrenom())
                        .nom(user.getNom())
                        .build();
            }
        }
        throw new RuntimeException("Refresh token invalide");
    }
}