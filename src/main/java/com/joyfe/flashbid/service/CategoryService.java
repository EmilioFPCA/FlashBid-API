package com.joyfe.flashbid.service;

import com.joyfe.flashbid.dto.CategoryRequest;
import com.joyfe.flashbid.dto.CategoryResponse;
import com.joyfe.flashbid.exception.DuplicateResourceException;
import com.joyfe.flashbid.exception.InvalidOperationException;
import com.joyfe.flashbid.exception.ResourceConflictException;
import com.joyfe.flashbid.exception.ResourceNotFoundException;
import com.joyfe.flashbid.mapper.CategoryMapper;
import com.joyfe.flashbid.model.Category;
import com.joyfe.flashbid.repository.AuctionRepository;
import com.joyfe.flashbid.repository.CategoryRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final AuctionRepository auctionRepository;
    private final CategoryMapper categoryMapper;

    public CategoryService(
            CategoryRepository categoryRepository,
            AuctionRepository auctionRepository,
            CategoryMapper categoryMapper
    ) {
        this.categoryRepository = categoryRepository;
        this.auctionRepository = auctionRepository;
        this.categoryMapper = categoryMapper;
    }

    public List<CategoryResponse> findAll() {
        return categoryRepository.findAll().stream()
                .map(categoryMapper::toResponse)
                .toList();
    }

    public CategoryResponse findById(Long id) {
        return categoryMapper.toResponse(getExistingCategory(id));
    }

    public CategoryResponse create(CategoryRequest request) {
        // TODO: Restringir a rol ADMIN cuando tengamos JWT.
        validateName(request);

        if (categoryRepository.findByNameIgnoreCase(request.name()).isPresent()) {
            throw new DuplicateResourceException("Ya existe una categoría con el nombre: " + request.name());
        }

        Category saved = categoryRepository.save(categoryMapper.toModel(request));
        return categoryMapper.toResponse(saved);
    }

    public CategoryResponse update(Long id, CategoryRequest request) {
        // TODO: Restringir a rol ADMIN cuando tengamos JWT.
        Category existing = getExistingCategory(id);
        validateName(request);

        categoryRepository.findByNameIgnoreCase(request.name())
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new DuplicateResourceException("Ya existe una categoría con el nombre: " + request.name());
                });

        existing.setName(request.name());
        existing.setDescription(request.description());
        return categoryMapper.toResponse(categoryRepository.save(existing));
    }

    public void delete(Long id) {
        // TODO: Restringir a rol ADMIN cuando tengamos JWT.
        getExistingCategory(id);

        if (!auctionRepository.findByCategoryId(id).isEmpty()) {
            throw new ResourceConflictException("No se puede eliminar la categoría porque tiene subastas asociadas");
        }

        categoryRepository.deleteById(id);
    }

    public Category getExistingCategory(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Categoría no encontrada con id: " + id));
    }

    private void validateName(CategoryRequest request) {
        if (request.name() == null || request.name().isBlank()) {
            throw new InvalidOperationException("El nombre de la categoría es obligatorio");
        }
    }
}
