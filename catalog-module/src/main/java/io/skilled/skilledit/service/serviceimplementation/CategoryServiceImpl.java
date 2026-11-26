package io.skilled.skilledit.service.serviceimplementation;

import io.skilled.skilledit.domain.Category;
import io.skilled.skilledit.dto.request.CreateCategoryRequestDto;
import io.skilled.skilledit.dto.request.PatchCategoryRequestDto;
import io.skilled.skilledit.dto.response.CategoryListWrapperDto;
import io.skilled.skilledit.dto.response.CategoryResponseDto;
import io.skilled.skilledit.exception.CategoryNotFoundException;
import io.skilled.skilledit.exception.DuplicateCategoryNameException;
import io.skilled.skilledit.mapper.CategoryMapper;
import io.skilled.skilledit.repository.CategoryRepository;
import io.skilled.skilledit.service.serviceinterface.CategoryService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@AllArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;

    @Override
    public CategoryListWrapperDto getAllCategories() {
        List<Category> categories = categoryRepository.findAll();
        return new CategoryListWrapperDto(categoryMapper.toDtoList(categories));
    }

    @Override
    @Transactional(readOnly = true)
    public CategoryResponseDto getCategoryById(UUID categoryId){
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new CategoryNotFoundException(categoryId));
        return categoryMapper.toDto(category);
    }

    @Override
    @Transactional
    public void deleteCategory(UUID categoryId){
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new CategoryNotFoundException(categoryId));
        Integer deletedDisplayOrder = category.getDisplayOrder();
        categoryRepository.delete(category);
        categoryRepository.shiftDisplayOrderDownAfter(deletedDisplayOrder);
    }

    @Override
    @Transactional
    public CategoryResponseDto patchCategory(UUID categoryId, PatchCategoryRequestDto requestDto){
        Category existingCategory = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new CategoryNotFoundException(categoryId));

        if (requestDto.categoryName() != null &&
            requestDto.categoryName().equalsIgnoreCase(existingCategory.getCategoryName()) &&
                requestDto.description().equalsIgnoreCase(existingCategory.getDescription()) &&
                requestDto.active().equals(existingCategory.getActive())
        ){
            throw new DuplicateCategoryNameException(requestDto.categoryName());
        }

        categoryMapper.updateEntityFromPatchDto(requestDto, existingCategory);
        Category savedCategory = categoryRepository.save(existingCategory);
        return categoryMapper.toDto(savedCategory);
    }

    @Override
    @Transactional
    public CategoryResponseDto createCategory(CreateCategoryRequestDto requestDto) {
        if (categoryRepository.existsByCategoryNameIgnoreCase(requestDto.categoryName())){
            throw new DuplicateCategoryNameException(requestDto.categoryName());
        }

        Category category = categoryMapper.toEntity(requestDto);
        category.setDisplayOrder(categoryRepository.findMaxDisplayOrder() + 1);
        Category savedCategory = categoryRepository.save(category);
        return categoryMapper.toDto(savedCategory);
    }
}
