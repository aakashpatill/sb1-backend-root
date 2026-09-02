package io.skilled.skilledit.service.serviceinterface;

import io.skilled.skilledit.dto.request.CreateCategoryRequestDto;
import io.skilled.skilledit.dto.request.PatchCategoryRequestDto;
import io.skilled.skilledit.dto.response.CategoryListWrapperDto;
import io.skilled.skilledit.dto.response.CategoryResponseDto;

import java.util.UUID;

public interface CategoryService {
    CategoryListWrapperDto getAllCategories();
    CategoryResponseDto createCategory(CreateCategoryRequestDto requestDto);
    CategoryResponseDto getCategoryById(UUID categoryId);
    void deleteCategory(UUID categoryId);
    CategoryResponseDto patchCategory(UUID categoryId, PatchCategoryRequestDto requestDto);
}
