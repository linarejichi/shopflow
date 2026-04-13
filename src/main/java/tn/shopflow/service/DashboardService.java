package tn.shopflow.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.shopflow.exception.ResourceNotFoundException;
import tn.shopflow.repository.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;

    @Transactional(readOnly = true)
    public Map<String, Object> getAdminDashboard() {
        Map<String, Object> stats = new HashMap<>();

        stats.put("chiffreAffairesGlobal", orderRepository.calculateGlobalRevenue());
        stats.put("totalCommandes", orderRepository.count());
        stats.put("totalUtilisateurs", userRepository.count());
        stats.put("totalProduits", productRepository.count());

        // Top 5 produits
        var topProduits = productRepository.findTopSelling(
                org.springframework.data.domain.PageRequest.of(0, 5));
        stats.put("topProduits", topProduits.stream().map(p -> Map.of(
                "id", p.getId(),
                "nom", p.getNom(),
                "totalVentes", p.getTotalVentes()
        )).toList());

        // Commandes récentes
        var commandesRecentes = orderRepository.findTop10ByOrderByDateCommandeDesc();
        stats.put("commandesRecentes", commandesRecentes.stream().map(o -> Map.of(
                "id", o.getId(),
                "numeroCommande", o.getNumeroCommande(),
                "statut", o.getStatut(),
                "totalTtc", o.getTotalTtc(),
                "dateCommande", o.getDateCommande()
        )).toList());

        // Avis en attente de modération
        stats.put("avisEnAttente", reviewRepository.findByApprouveFalse().size());

        return stats;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getSellerDashboard(String email) {
        var seller = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Vendeur non trouvé"));

        Map<String, Object> stats = new HashMap<>();

        stats.put("revenus", orderRepository.calculateSellerRevenue(seller.getId()));
        stats.put("commandesEnAttente", orderRepository.countPendingOrdersBySeller(seller.getId()));

        // Alertes stock faible (seuil : 5)
        var stockFaible = productRepository.findLowStock(seller.getId(), 5);
        stats.put("alertesStockFaible", stockFaible.stream().map(p -> Map.of(
                "id", p.getId(),
                "nom", p.getNom(),
                "stock", p.getStock()
        )).toList());

        // Mes produits actifs
        var mesProduits = productRepository.findBySellerIdAndActif(
                seller.getId(), true, org.springframework.data.domain.PageRequest.of(0, 5));
        stats.put("produitsActifs", mesProduits.getTotalElements());

        return stats;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getCustomerDashboard(String email) {
        var customer = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Client non trouvé"));

        Map<String, Object> stats = new HashMap<>();

        var commandesEnCours = orderRepository.findByCustomerIdOrderByDateCommandeDesc(
                customer.getId(),
                org.springframework.data.domain.PageRequest.of(0, 5));
        stats.put("commandesRecentes", commandesEnCours.getContent().stream().map(o -> Map.of(
                "id", o.getId(),
                "numeroCommande", o.getNumeroCommande(),
                "statut", o.getStatut(),
                "totalTtc", o.getTotalTtc(),
                "dateCommande", o.getDateCommande()
        )).toList());

        stats.put("totalCommandes", commandesEnCours.getTotalElements());

        return stats;
    }
}