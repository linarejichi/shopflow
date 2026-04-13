package tn.shopflow;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import tn.shopflow.entity.*;
import tn.shopflow.enums.CouponType;
import tn.shopflow.enums.OrderStatus;
import tn.shopflow.enums.Role;
import tn.shopflow.repository.*;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CartRepository cartRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final AddressRepository addressRepository;
    private final CouponRepository couponRepository;
    private final OrderRepository orderRepository;
    private final ReviewRepository reviewRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            log.info("Base déjà initialisée, skip.");
            return;
        }

        log.info("Initialisation des données de démonstration...");

        // 1. USERS
        User admin = userRepository.save(User.builder()
                .prenom("Super").nom("Admin")
                .email("admin@shopflow.tn")
                .password(passwordEncoder.encode("Admin1234!"))
                .role(Role.ADMIN).actif(true).build());

        User seller = userRepository.save(User.builder()
                .prenom("Ahmed").nom("Sellami")
                .email("vendeur@shopflow.tn")
                .password(passwordEncoder.encode("Seller1234!"))
                .role(Role.SELLER).actif(true)
                .nomBoutique("BioGlow Official")
                .descriptionBoutique("La boutique officielle de parapharmacie bio.")
                .build());

        User customer = userRepository.save(User.builder()
                .prenom("Sarra").nom("Trabelsi")
                .email("client@shopflow.tn")
                .password(passwordEncoder.encode("Client1234!"))
                .role(Role.CUSTOMER).actif(true).build());

        // 2. CART pour le client
        cartRepository.save(Cart.builder().customer(customer).build());

        // 3. ADRESSE
        addressRepository.save(Address.builder()
                .user(customer)
                .rue("12 Rue de Carthage")
                .ville("Tunis")
                .codePostal("1000")
                .pays("Tunisie")
                .principal(true).build());

        // 4. CATEGORIES
        Category visage = categoryRepository.save(Category.builder()
                .nom("Visage").description("Soins bio pour le visage").build());
        Category corps = categoryRepository.save(Category.builder()
                .nom("Corps").description("Soins corporels naturels").build());
        Category serums = categoryRepository.save(Category.builder()
                .nom("Sérums").description("Sérums concentrés").parent(visage).build());

        // 5. PRODUCTS
        Product serum = productRepository.save(Product.builder()
                .seller(seller)
                .nom("Sérum Vitamine C")
                .description("Sérum éclat bio pour le visage")
                .prix(45.0).prixPromo(39.9).stock(50).actif(true).totalVentes(10)
                .images(List.of("https://images.unsplash.com/photo-1620916566398-39f1143ab7be?w=400"))
                .categories(List.of(visage, serums))
                .build());

        productRepository.save(Product.builder()
                .seller(seller)
                .nom("Crème Aloe Vera")
                .description("Hydratation intense 24h")
                .prix(25.5).stock(30).actif(true).totalVentes(5)
                .images(List.of("https://images.unsplash.com/photo-1556227702-d1e4e7b5c232?w=400"))
                .categories(List.of(visage))
                .build());

        // 6. COUPON
        couponRepository.save(Coupon.builder()
                .code("BIOGLOW10").type(CouponType.PERCENT)
                .valeur(10.0).usagesMax(100).actif(true).build());

// 7. ORDER
        Order order = Order.builder()
                .customer(customer)
                .numeroCommande("ORD-2026-001")
                .adresseLivraison("12 Rue de Carthage, Tunis 1000, Tunisie")
                .sousTotal(39.9).fraisLivraison(0.0).totalTtc(39.9)
                .statut(OrderStatus.DELIVERED)
                .isNew(false)
                .build();

        Order savedOrder = orderRepository.save(order);

        OrderItem orderItem = OrderItem.builder()
                .order(savedOrder)
                .product(serum)
                .quantite(1)
                .prixUnitaire(39.9)
                .build();

        savedOrder.getItems().add(orderItem);
        orderRepository.save(savedOrder);

// 8. REVIEW
        reviewRepository.save(Review.builder()
                .customer(customer).product(serum)
                .note(5).commentaire("Excellent produit, je recommande !")
                .approuve(true).build());

        log.info("Données initialisées !");
        log.info("admin@shopflow.tn / Admin1234!");
        log.info("vendeur@shopflow.tn / Seller1234!");
        log.info("client@shopflow.tn / Client1234!");
    }
}