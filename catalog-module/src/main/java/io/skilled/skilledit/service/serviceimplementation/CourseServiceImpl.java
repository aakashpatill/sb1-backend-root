package io.skilled.skilledit.service.serviceimplementation;

import io.skilled.skilledit.access.CourseAccessPolicy;
import io.skilled.skilledit.domain.Category;
import io.skilled.skilledit.domain.Course;
import io.skilled.skilledit.domain.Lesson;
import io.skilled.skilledit.domain.Section;
import io.skilled.skilledit.dto.request.CreateCourseRequestDto;
import io.skilled.skilledit.dto.response.CourseResponseDto;
import io.skilled.skilledit.dto.response.PublishViolation;
import io.skilled.skilledit.exception.CategoryNotFoundException;
import io.skilled.skilledit.exception.CourseNotFoundException;
import io.skilled.skilledit.exception.CoursePublishValidationException;
import io.skilled.skilledit.exception.DuplicateCourseTitleException;
import io.skilled.skilledit.exception.InvalidCourseStatusException;
import io.skilled.skilledit.internal.CourseStatus;
import io.skilled.skilledit.internal.LessonType;
import io.skilled.skilledit.internal.VideoStatus;
import io.skilled.skilledit.mapper.CourseMapper;
import io.skilled.skilledit.repository.CategoryRepository;
import io.skilled.skilledit.repository.CourseRepository;
import io.skilled.skilledit.service.serviceinterface.CourseService;
import io.skilled.skilledit.service.serviceinterface.StorageService;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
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
    private final CourseAccessPolicy courseAccessPolicy;

    public CourseServiceImpl(
            CourseRepository courseRepository,
            CategoryRepository categoryRepository,
            CourseMapper courseMapper, StorageService storageService,
            CourseAccessPolicy courseAccessPolicy
    ){
        this.courseRepository = courseRepository;
        this.categoryRepository = categoryRepository;
        this.courseMapper = courseMapper;
        this.storageService = storageService;
        this.courseAccessPolicy = courseAccessPolicy;
    }


    @Override
    @Transactional
    public CourseResponseDto createCourse(CreateCourseRequestDto requestDto, UUID instructorId) {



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
        course.setInstructorId(instructorId);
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
    public CourseResponseDto getCourseById(UUID courseId, @Nullable UUID viewerId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new CourseNotFoundException(courseId));
        courseAccessPolicy.requirePubliclyVisible(course, viewerId);
        return courseMapper.toDto(course);
    }

    @Override
    @Transactional
    public CourseResponseDto publishCourse(UUID courseId, UUID instructorId) {
        Course course = findOwnedCourse(courseId, instructorId);
        rejectIfArchived(course, "published");
        if (course.getStatus() == CourseStatus.PUBLISHED) {
            return courseMapper.toDto(course);
        }

        List<PublishViolation> violations = collectPublishViolations(course);
        if (!violations.isEmpty()) {
            throw new CoursePublishValidationException(violations);
        }

        course.setStatus(CourseStatus.PUBLISHED);
        course.setPublishedAt(Instant.now());
        Course saved = courseRepository.save(course);
        log.info("Published course {}", courseId);
        return courseMapper.toDto(saved);
    }

    @Override
    @Transactional
    public CourseResponseDto unpublishCourse(UUID courseId, UUID instructorId) {
        return unpublish(findOwnedCourse(courseId, instructorId));
    }

    @Override
    @Transactional
    public CourseResponseDto adminUnpublishCourse(UUID courseId, UUID adminId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new CourseNotFoundException(courseId));
        log.warn("Admin {} is unpublishing course {}", adminId, courseId);
        return unpublish(course);
    }

    private CourseResponseDto unpublish(Course course) {
        UUID courseId = course.getCourseId();
        rejectIfArchived(course, "unpublished");
        if (course.getStatus() == CourseStatus.DRAFT) {
            return courseMapper.toDto(course);
        }

        course.setStatus(CourseStatus.DRAFT);
        course.setPublishedAt(null);
        Course saved = courseRepository.save(course);
        log.info("Unpublished course {}", courseId);
        return courseMapper.toDto(saved);
    }

    private Course findOwnedCourse(UUID courseId, UUID instructorId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new CourseNotFoundException(courseId));
        courseAccessPolicy.requireOwner(course, instructorId);
        return course;
    }

    private static void rejectIfArchived(Course course, String action) {
        if (course.getStatus() == CourseStatus.ARCHIVED) {
            throw new InvalidCourseStatusException(
                    "Course " + course.getCourseId() + " is ARCHIVED and cannot be " + action);
        }
    }

    /** Collects every reason the course cannot be published, so the FE can show them all at once. */
    private static List<PublishViolation> collectPublishViolations(Course course) {
        List<PublishViolation> violations = new ArrayList<>();
        if (course.getSections().isEmpty()) {
            violations.add(new PublishViolation(PublishViolation.NO_SECTIONS, null, null, "Course has no sections"));
            return violations;
        }
        for (Section section : course.getSections()) {
            if (section.getLessons().isEmpty()) {
                violations.add(new PublishViolation(PublishViolation.EMPTY_SECTION, section.getSectionId(), null,
                        "Section '" + section.getTitle() + "' has no lessons"));
                continue;
            }
            for (Lesson lesson : section.getLessons()) {
                if (lesson.getLessonType() == LessonType.VIDEO && lesson.getVideoStatus() != VideoStatus.READY) {
                    violations.add(new PublishViolation(PublishViolation.VIDEO_NOT_READY,
                            section.getSectionId(), lesson.getLessonId(),
                            "Lesson '" + lesson.getTitle() + "' video is " + lesson.getVideoStatus()));
                }
            }
        }
        return violations;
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
