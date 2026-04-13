package tn.shopflow.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.shopflow.dto.response.CategoryResponse;
import tn.shopflow.entity.Category;
import tn.shopflow.exception.BusinessException;
import tn.shopflow.exception.ResourceNotFoundException;
import tn.shopflow.repository.CategoryRepository;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;

    @Transactional(readOnly = true)
    public List<CategoryResponse> getTree() {
        return categoryRepository.findByParentIsNull()
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional
    public CategoryResponse create(String nom, String description, Long parentId) {
        if (categoryRepository.existsByNom(nom))
            throw new BusinessException("Une catégorie avec ce nom existe déjà.");

        Category parent = null;
        if (parentId != null) {
            parent = categoryRepository.findById(parentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Catégorie parente", parentId));
        }

        Category cat = Category.builder().nom(nom).description(description).parent(parent).build();
        return toResponse(categoryRepository.save(cat));
    }

    @Transactional
    public void delete(Long id) {
        categoryRepository.deleteById(id);
    }

    private CategoryResponse toResponse(Category c) {
        // Étape 1 : On récupère les enfants depuis l'entité (getChildren)
        List<CategoryResponse> subs = c.getChildren() == null ? List.of() :
                c.getChildren().stream().map(this::toResponse).collect(Collectors.toList());

        // Étape 2 : On construit la réponse (CategoryResponse)
        return CategoryResponse.builder()
                .id(c.getId())
                .nom(c.getNom())
                .description(c.getDescription())
                .parentId(c.getParent() != null ? c.getParent().getId() : null)
                .children(subs) // <-- CORRECTION : On utilise .children() au lieu de .sousCategories()
                .build();
    }
}