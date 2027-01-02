package io.skilled.skilledit.service;

import io.skilled.skilledit.access.CourseAccessPolicy;
import io.skilled.skilledit.domain.Course;
import io.skilled.skilledit.domain.Section;
import io.skilled.skilledit.dto.request.CreateVideoLessonRequestDto;
import io.skilled.skilledit.dto.request.VideoUploadUrlRequestDto;
import io.skilled.skilledit.exception.CourseAccessDeniedException;
import io.skilled.skilledit.repository.LessonRepository;
import io.skilled.skilledit.repository.SectionRepository;
import io.skilled.skilledit.service.serviceimplementation.LessonVideoServiceImpl;
import io.skilled.skilledit.service.serviceinterface.VideoStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LessonVideoServiceImplTest {

    private static final UUID INSTRUCTOR = UUID.randomUUID();

    @Mock LessonRepository lessonRepository;
    @Mock SectionRepository sectionRepository;
    @Mock VideoStorageService videoStorageService;
    @Mock ApplicationEventPublisher eventPublisher;

    private LessonVideoServiceImpl service;
    private Section section;

    @BeforeEach
    void setUp() {
        service = new LessonVideoServiceImpl(lessonRepository, sectionRepository, videoStorageService, eventPublisher,
                new CourseAccessPolicy((learnerId, courseId) -> false));
        Course course = Course.builder().courseId(UUID.randomUUID()).instructorId(INSTRUCTOR).title("C").build();
        section = Section.builder().sectionId(UUID.randomUUID()).title("S").displayOrder(1).build();
        course.addSection(section);
        when(sectionRepository.findById(section.getSectionId())).thenReturn(Optional.of(section));
    }

    @Test
    void nonOwnerCannotRequestUploadUrl() {
        var dto = new VideoUploadUrlRequestDto("a.mp4", "video/mp4", 100L);

        assertThatThrownBy(() -> service.requestUploadUrl(section.getSectionId(), dto, UUID.randomUUID()))
                .isInstanceOf(CourseAccessDeniedException.class);
        verifyNoInteractions(videoStorageService);
    }

    @Test
    void nonOwnerCannotCreateVideoLesson() {
        var dto = new CreateVideoLessonRequestDto("Intro", "some/path.mp4");

        assertThatThrownBy(() -> service.createVideoLesson(section.getSectionId(), dto, UUID.randomUUID()))
                .isInstanceOf(CourseAccessDeniedException.class);
        verifyNoInteractions(videoStorageService, lessonRepository, eventPublisher);
    }
}
