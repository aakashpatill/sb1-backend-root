package io.skilled.skilledit.controller;

import io.skilled.skilledit.controller.api.CategoryApi;
import io.skilled.skilledit.dto.request.CreateCategoryRequestDto;
import io.skilled.skilledit.dto.request.PatchCategoryRequestDto;
import io.skilled.skilledit.dto.response.CategoryListWrapperDto;
import io.skilled.skilledit.dto.response.CategoryResponseDto;
import io.skilled.skilledit.service.serviceinterface.CategoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/category")
public class CategoryController implements CategoryApi {

    private final CategoryService categoryService;

    @Override
    @GetMapping
    public ResponseEntity<CategoryListWrapperDto> getCategories() {
        CategoryListWrapperDto response = categoryService.getAllCategories();
        return ResponseEntity.ok(response);
    }

    @Override
    @GetMapping("/{id}")
    public ResponseEntity<CategoryResponseDto> getCategoryById(@PathVariable("id") UUID id){
        CategoryResponseDto category = categoryService.getCategoryById(id);
        System.out.println(category + "here is the data");
        return ResponseEntity.ok(category);
    }

    @Override
    @PostMapping
    public ResponseEntity<CategoryResponseDto> createCategory(@Valid @RequestBody CreateCategoryRequestDto requestDto){
        CategoryResponseDto response = categoryService.createCategory(requestDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Override
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCategory(@PathVariable("id") UUID id){
        categoryService.deleteCategory(id);
        return ResponseEntity.noContent().build();
    }

    @Override
    @PatchMapping("/{id}")
    public ResponseEntity<CategoryResponseDto> patchCategory(
            @PathVariable("id") UUID id,
            @RequestBody PatchCategoryRequestDto requestDto
            ) {
        CategoryResponseDto response = categoryService.patchCategory(id, requestDto);
        return ResponseEntity.ok(response);
    }
}
