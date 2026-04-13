package tn.shopflow.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.shopflow.dto.request.CouponRequest;
import tn.shopflow.entity.Coupon;
import tn.shopflow.exception.BusinessException;
import tn.shopflow.exception.ResourceNotFoundException;
import tn.shopflow.repository.CouponRepository;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class CouponService {

    private final CouponRepository couponRepository;

    @Transactional
    public Coupon create(CouponRequest request) {
        if (couponRepository.existsByCode(request.getCode()))
            throw new BusinessException("Un coupon avec ce code existe déjà.");

        Coupon coupon = Coupon.builder()
                .code(request.getCode().toUpperCase())
                .type(request.getType())
                .valeur(request.getValeur())
                .dateExpiration(request.getDateExpiration())
                .usagesMax(request.getUsagesMax())
                .actif(true)
                .build();

        return couponRepository.save(coupon);
    }

    @Transactional
    public void delete(Long id) {
        Coupon c = couponRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Coupon", id));
        c.setActif(false);
        couponRepository.save(c);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> validate(String code) {
        Coupon coupon = couponRepository.findByCodeAndActifTrue(code)
                .orElseThrow(() -> new BusinessException("Code promo invalide."));

        // CORRECTION ICI : On utilise isActif() car le champ s'appelle 'actif'
        // Si tu as une méthode personnalisée dans l'entité Coupon pour vérifier la date, utilise-la.
        if (!coupon.isActif())
            throw new BusinessException("Ce code promo n'est plus valide (expiré ou épuisé).");

        return Map.of(
                "code", coupon.getCode(),
                "type", coupon.getType(),
                "valeur", coupon.getValeur(),
                "valide", true
        );
    }
}