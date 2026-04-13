package tn.shopflow.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.shopflow.dto.request.ReviewRequest;
import tn.shopflow.dto.response.ReviewResponse;
import tn.shopflow.entity.Product;
import tn.shopflow.entity.Review;
import tn.shopflow.entity.User;
import tn.shopflow.exception.BusinessException;
import tn.shopflow.exception.ResourceNotFoundException;
import tn.shopflow.repository.OrderRepository;
import tn.shopflow.repository.ProductRepository;
import tn.shopflow.repository.ReviewRepository;
import tn.shopflow.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;

    @Transactional
    public ReviewResponse createReview(ReviewRequest request, String email) {
        User customer = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé"));

        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Produit non trouvé"));

        // Vérification : le client doit avoir acheté le produit
        if (!orderRepository.hasCustomerBoughtProduct(customer.getId(), product.getId())) {
            throw new BusinessException("Vous devez acheter ce produit avant de laisser un avis");
        }

        // Un avis par client par produit
        if (reviewRepository.existsByCustomerIdAndProductId(customer.getId(), product.getId())) {
            throw new BusinessException("Vous avez déjà laissé un avis pour ce produit");
        }

        Review review = Review.builder()
                .customer(customer)
                .product(product)
                .note(request.getNote())
                .commentaire(request.getCommentaire())
                .approuve(false)
                .build();

        return toResponse(reviewRepository.save(review));
    }

    @Transactional(readOnly = true)
    public Page<ReviewResponse> getProductReviews(Long productId, int page, int size) {
        return reviewRepository.findByProductIdAndApprouveTrue(productId, PageRequest.of(page, size))
                .map(this::toResponse);
    }

    @Transactional
    public ReviewResponse approveReview(Long id) {
        Review review = reviewRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Avis non trouvé"));
        review.setApprouve(true);
        return toResponse(reviewRepository.save(review));
    }

    private ReviewResponse toResponse(Review r) {
        return ReviewResponse.builder()
                .id(r.getId())
                .productId(r.getProduct().getId())
                .customerName(r.getCustomer().getPrenom() + " " + r.getCustomer().getNom())
                .note(r.getNote())
                .commentaire(r.getCommentaire())
                .dateCreation(r.getDateCreation())
                .approuve(r.isApprouve())
                .build();
    }
}