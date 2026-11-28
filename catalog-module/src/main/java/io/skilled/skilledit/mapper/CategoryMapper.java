package io.skilled.skilledit.mapper;

import io.skilled.skilledit.domain.Category;
import io.skilled.skilledit.dto.request.PatchCategoryRequestDto;
import io.skilled.skilledit.dto.response.CategoryListWrapperDto;
import io.skilled.skilledit.dto.response.CategoryResponseDto;
import io.skilled.skilledit.dto.request.CreateCategoryRequestDto;
import org.mapstruct.*;

import java.util.List;

@Mapper(componentModel = "spring")
public interface CategoryMapper {

    @Mapping(target = "categoryId", ignore = true)
    @Mapping(target = "displayOrder", ignore = true)
    @Mapping(target = "active", defaultValue = "true")
    Category toEntity(CreateCategoryRequestDto requestDto);

    CategoryResponseDto toDto(Category category);

    List<CategoryResponseDto> toDtoList(List<Category> categories);

    @Mapping(target = "categoryId", ignore = true)
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateEntityFromPatchDto(PatchCategoryRequestDto dto, @MappingTarget Category entity);
}
