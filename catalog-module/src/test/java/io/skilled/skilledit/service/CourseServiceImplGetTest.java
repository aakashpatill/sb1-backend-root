package io.skilled.skilledit.service;

import io.skilled.skilledit.access.CourseAccessPolicy;
import io.skilled.skilledit.domain.Course;
import io.skilled.skilledit.exception.CourseNotFoundException;
import io.skilled.skilledit.internal.CourseStatus;
import io.skilled.skilledit.mapper.CourseMapper;
import io.skilled.skilledit.repository.CategoryRepository;
import io.skilled.skilledit.repository.CourseRepository;
import io.skilled.skilledit.service.serviceimplementation.CourseServiceImpl;
import io.skilled.skilledit.service.serviceinterface.StorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CourseServiceImplGetTest {

    private static final UUID INSTRUCTOR = UUID.randomUUID();

    @Mock CourseRepository courseRepository;
    @Mock CategoryRepository categoryRepository;
    @Mock CourseMapper courseMapper;
    @Mock StorageService storageService;

    private CourseServiceImpl service;
    private Course course;

    @BeforeEach
    void setUp() {
        service = new CourseServiceImpl(courseRepository, categoryRepository, courseMapper, storageService,
                new CourseAccessPolicy((learnerId, courseId) -> false));
        course = Course.builder().courseId(UUID.randomUUID()).instructorId(INSTRUCTOR).title("C").build();
        when(courseRepository.findById(course.getCourseId())).thenReturn(Optional.of(course));
    }

    @ParameterizedTest
    @EnumSource(value = CourseStatus.class, names = {"DRAFT", "ARCHIVED"})
    void unpublishedCourseIsNotFoundForStrangers(CourseStatus status) {
        course.setStatus(status);

        assertThatThrownBy(() -> service.getCourseById(course.getCourseId(), null))
                .isInstanceOf(CourseNotFoundException.class);
        assertThatThrownBy(() -> service.getCourseById(course.getCourseId(), UUID.randomUUID()))
                .isInstanceOf(CourseNotFoundException.class);
        verify(courseMapper, never()).toDto(course);
    }

    @Test
    void ownerSeesDraft() {
        course.setStatus(CourseStatus.DRAFT);

        service.getCourseById(course.getCourseId(), INSTRUCTOR);

        verify(courseMapper).toDto(course);
    }

    @Test
    void anyoneSeesPublishedCourse() {
        course.setStatus(CourseStatus.PUBLISHED);

        service.getCourseById(course.getCourseId(), null);

        verify(courseMapper).toDto(course);
    }
}
