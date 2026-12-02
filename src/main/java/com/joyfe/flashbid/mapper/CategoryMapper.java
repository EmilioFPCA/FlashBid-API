package com.joyfe.flashbid.mapper;

import com.joyfe.flashbid.dto.CategoryRequest;
import com.joyfe.flashbid.dto.CategoryResponse;
import com.joyfe.flashbid.model.Category;
import org.springframework.stereotype.Component;

@Component
public class CategoryMapper {

    public Category toModel(Long id, CategoryRequest request) {
        return new Category(id, request.name(), request.description());
    }

    public CategoryResponse toResponse(Category category) {
        return new CategoryResponse(category.id(), category.name(), category.description());
    }
}
