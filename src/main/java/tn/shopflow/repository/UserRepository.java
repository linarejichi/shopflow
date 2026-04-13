package tn.shopflow.repository;


import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.shopflow.entity.User;
import tn.shopflow.enums.Role;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    // Recherche un utilisateur par son email (utilisé pour le Login)
    Optional<User> findByEmail(String email);

    // Vérifie si un email existe déjà (utilisé pour le Register)
    boolean existsByEmail(String email);

    // Récupère la liste des utilisateurs selon leur rôle (ADMIN, SELLER, CUSTOMER)
    List<User> findByRole(Role role);

    // CETTE LIGNE EST COMMENTÉE CAR LE CHAMP 'resetPasswordToken' N'EXISTE PAS DANS User.java
    // Si vous l'ajoutez dans l'entité User, vous pourrez décommenter cette ligne.
    // Optional<User> findByResetPasswordToken(String token);
}