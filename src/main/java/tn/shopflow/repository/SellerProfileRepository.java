package tn.shopflow.repository;


import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.shopflow.entity.SellerProfile;
import java.util.Optional;

@Repository
public interface SellerProfileRepository extends JpaRepository<SellerProfile, Long> {

    /**
     * Trouve le profil boutique via l'ID de l'utilisateur (relation OneToOne).
     */
    Optional<SellerProfile> findByUserId(Long userId);
}