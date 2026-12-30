package io.skilled.skilledit.service;

import io.skilled.skilledit.access.CourseAccessPolicy;
import io.skilled.skilledit.domain.Course;
import io.skilled.skilledit.domain.Lesson;
import io.skilled.skilledit.domain.Section;
import io.skilled.skilledit.dto.response.PublishViolation;
import io.skilled.skilledit.exception.CourseAccessDeniedException;
import io.skilled.skilledit.exception.CourseNotFoundException;
import io.skilled.skilledit.exception.CoursePublishValidationException;
import io.skilled.skilledit.exception.InvalidCourseStatusException;
import io.skilled.skilledit.internal.CourseStatus;
import io.skilled.skilledit.internal.LessonType;
import io.skilled.skilledit.internal.VideoStatus;
import io.skilled.skilledit.mapper.CourseMapper;
import io.skilled.skilledit.repository.CategoryRepository;
import io.skilled.skilledit.repository.CourseRepository;
import io.skilled.skilledit.service.serviceimplementation.CourseServiceImpl;
import io.skilled.skilledit.service.serviceinterface.StorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CourseServiceImplPublishTest {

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
        course = Course.builder().courseId(UUID.randomUUID()).instructorId(INSTRUCTOR).title("C").status(CourseStatus.DRAFT).build();
        lenient().when(courseRepository.findById(course.getCourseId())).thenReturn(Optional.of(course));
        lenient().when(courseRepository.save(any(Course.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void publishesValidCourse() {
        Section s = section("S1");
        s.getLessons().add(lesson("L1", LessonType.VIDEO, VideoStatus.READY));
        course.addSection(s);

        service.publishCourse(course.getCourseId(), INSTRUCTOR);

        assertThat(course.getStatus()).isEqualTo(CourseStatus.PUBLISHED);
        assertThat(course.getPublishedAt()).isNotNull();
        verify(courseRepository).save(course);
    }

    @Test
    void rejectsCourseWithoutSections() {
        assertThat(violationCodes()).containsExactly(PublishViolation.NO_SECTIONS);
        assertThat(course.getStatus()).isEqualTo(CourseStatus.DRAFT);
        verify(courseRepository, never()).save(any());
    }

    @Test
    void collectsAllViolations() {
        Section empty = section("Empty");
        Section videos = section("Videos");
        Lesson processing = lesson("P", LessonType.VIDEO, VideoStatus.PROCESSING);
        videos.getLessons().addAll(List.of(processing, lesson("F", LessonType.VIDEO, VideoStatus.FAILED)));
        course.addSection(empty);
        course.addSection(videos);

        CoursePublishValidationException ex = catchViolation();

        assertThat(ex.getViolations()).extracting(PublishViolation::code).containsExactly(
                PublishViolation.EMPTY_SECTION, PublishViolation.VIDEO_NOT_READY, PublishViolation.VIDEO_NOT_READY);
        PublishViolation first = ex.getViolations().get(1);
        assertThat(first.sectionId()).isEqualTo(videos.getSectionId());
        assertThat(first.lessonId()).isEqualTo(processing.getLessonId());
        assertThat(first.message()).contains("PROCESSING");
    }

    @Test
    void nonVideoLessonDoesNotNeedReadyStatus() {
        Section s = section("S1");
        s.getLessons().add(lesson("Text", LessonType.TEXT, null));
        course.addSection(s);

        service.publishCourse(course.getCourseId(), INSTRUCTOR);

        assertThat(course.getStatus()).isEqualTo(CourseStatus.PUBLISHED);
    }

    @Test
    void rejectsOtherInstructor() {
        assertThatThrownBy(() -> service.publishCourse(course.getCourseId(), UUID.randomUUID()))
                .isInstanceOf(CourseAccessDeniedException.class);
        assertThatThrownBy(() -> service.unpublishCourse(course.getCourseId(), UUID.randomUUID()))
                .isInstanceOf(CourseAccessDeniedException.class);
    }

    @Test
    void rejectsArchivedCourse() {
        course.setStatus(CourseStatus.ARCHIVED);
        assertThatThrownBy(() -> service.publishCourse(course.getCourseId(), INSTRUCTOR))
                .isInstanceOf(InvalidCourseStatusException.class);
        assertThatThrownBy(() -> service.unpublishCourse(course.getCourseId(), INSTRUCTOR))
                .isInstanceOf(InvalidCourseStatusException.class);
    }

    @Test
    void publishIsIdempotent() {
        Instant publishedAt = Instant.parse("2026-01-01T00:00:00Z");
        course.setStatus(CourseStatus.PUBLISHED);
        course.setPublishedAt(publishedAt);

        service.publishCourse(course.getCourseId(), INSTRUCTOR);

        assertThat(course.getPublishedAt()).isEqualTo(publishedAt);
        verify(courseRepository, never()).save(any());
    }

    @Test
    void unpublishMovesBackToDraft() {
        course.setStatus(CourseStatus.PUBLISHED);
        course.setPublishedAt(Instant.now());

        service.unpublishCourse(course.getCourseId(), INSTRUCTOR);

        assertThat(course.getStatus()).isEqualTo(CourseStatus.DRAFT);
        assertThat(course.getPublishedAt()).isNull();
        verify(courseRepository).save(course);
    }

    @Test
    void unpublishDraftIsNoOp() {
        service.unpublishCourse(course.getCourseId(), INSTRUCTOR);
        verify(courseRepository, never()).save(any());
    }

    @Test
    void unknownCourseIsNotFound() {
        UUID missing = UUID.randomUUID();
        when(courseRepository.findById(missing)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.publishCourse(missing, INSTRUCTOR))
                .isInstanceOf(CourseNotFoundException.class);
    }

    private List<String> violationCodes() {
        return catchViolation().getViolations().stream().map(PublishViolation::code).toList();
    }

    private CoursePublishValidationException catchViolation() {
        try {
            service.publishCourse(course.getCourseId(), INSTRUCTOR);
        } catch (CoursePublishValidationException ex) {
            return ex;
        }
        throw new AssertionError("expected CoursePublishValidationException");
    }

    private static Section section(String title) {
        return Section.builder().sectionId(UUID.randomUUID()).title(title).build();
    }

    private static Lesson lesson(String title, LessonType type, VideoStatus status) {
        return Lesson.builder().lessonId(UUID.randomUUID()).title(title).lessonType(type).videoStatus(status).build();
    }
}
