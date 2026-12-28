package io.skilled.skilledit.service.serviceimplementation;

import io.skilled.skilledit.domain.Category;
import io.skilled.skilledit.domain.Course;
import io.skilled.skilledit.dto.request.CreateCourseRequestDto;
import io.skilled.skilledit.dto.response.CourseResponseDto;
import io.skilled.skilledit.exception.CategoryNotFoundException;
import io.skilled.skilledit.exception.CourseNotFoundException;
import io.skilled.skilledit.exception.DuplicateCourseTitleException;
import io.skilled.skilledit.internal.CourseStatus;
import io.skilled.skilledit.mapper.CourseMapper;
import io.skilled.skilledit.repository.CategoryRepository;
import io.skilled.skilledit.repository.CourseRepository;
import io.skilled.skilledit.service.serviceinterface.CourseService;
import io.skilled.skilledit.service.serviceinterface.StorageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

@Slf4j
@Service
public class CourseServiceImpl implements CourseService {

    private static final Pattern NONLATIN = Pattern.compile("[^\\w-]");
    private static final Pattern WHITESPACE = Pattern.compile("[\\s]");

    private final CourseRepository courseRepository;
    private final CategoryRepository categoryRepository;
    private final CourseMapper courseMapper;
    private final StorageService storageService;

    public CourseServiceImpl(
            CourseRepository courseRepository,
            CategoryRepository categoryRepository,
            CourseMapper courseMapper, StorageService storageService
    ){
        this.courseRepository = courseRepository;
        this.categoryRepository = categoryRepository;
        this.courseMapper = courseMapper;
        this.storageService = storageService;
    }


    @Override
    @Transactional
    public CourseResponseDto createCourse(CreateCourseRequestDto requestDto, UUID teacherId) {



        //1. Verify title uniqueness
        if (courseRepository.existsByTitleIgnoreCase(requestDto.title())){
            throw new DuplicateCourseTitleException(requestDto.title());
        }

        //2. Verify Category Exists
        Category category = categoryRepository.findById(requestDto.categoryId())
                .orElseThrow(() -> new CategoryNotFoundException(requestDto.categoryId()));

        String normalisedThumbnailPath = requestDto.thumbnailUrl() != null
                ? requestDto.thumbnailUrl().trim()
                : null;
        log.info("{}test", normalisedThumbnailPath);
        storageService.validateThumbnailExits(normalisedThumbnailPath);
        // 3. Map Dto to entity
        Course course = courseMapper.toEntity(requestDto);
        course.setThumbnailUrl(normalisedThumbnailPath);
        course.setTeacherId(teacherId);
        course.setCategory(category);
        course.setStatus(CourseStatus.DRAFT);
        course.setSlug(generateUniqueSlug(requestDto.title()));
        course.setTotalSections(0);

        // 4. Save & Map to response
        Course savedCourse = courseRepository.save(course);

        log.info("Created draft course '{}' (ID: {} with thumbnail: {}", savedCourse.getTitle(), savedCourse.getCourseId(), savedCourse.getThumbnailUrl());
        return courseMapper.toDto(savedCourse);
    }

    @Override
    @Transactional(readOnly = true)
    public CourseResponseDto getCourseById(UUID courseId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new CourseNotFoundException(courseId));
        return courseMapper.toDto(course);
    }

    // Slug generation utility method
    private String generateUniqueSlug(String title){
        String baseSlug = toSlug(title);
        String slug = baseSlug;
        int count = 1;

        while (courseRepository.existsBySlug(slug)){
            slug = baseSlug + "-" + count++;
        }
        return slug;
    }

    private String toSlug(String input){
        String nowhitespace = WHITESPACE.matcher(input).replaceAll("-");
        String normalised = Normalizer.normalize(nowhitespace, Normalizer.Form.NFD);
        String slug = NONLATIN.matcher(normalised).replaceAll("");
        return slug.toLowerCase(Locale.ENGLISH);
    }
}
