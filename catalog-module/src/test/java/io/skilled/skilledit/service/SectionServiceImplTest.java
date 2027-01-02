package io.skilled.skilledit.service;

import io.skilled.skilledit.access.CourseAccessPolicy;
import io.skilled.skilledit.domain.Course;
import io.skilled.skilledit.domain.Section;
import io.skilled.skilledit.dto.request.CreateSectionRequestDto;
import io.skilled.skilledit.exception.CourseAccessDeniedException;
import io.skilled.skilledit.exception.CourseNotFoundException;
import io.skilled.skilledit.exception.SectionNotFoundException;
import io.skilled.skilledit.internal.CourseStatus;
import io.skilled.skilledit.mapper.SectionMapper;
import io.skilled.skilledit.repository.CourseRepository;
import io.skilled.skilledit.repository.SectionRepository;
import io.skilled.skilledit.service.serviceimplementation.SectionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SectionServiceImplTest {

    private static final UUID INSTRUCTOR = UUID.randomUUID();

    @Mock CourseRepository courseRepository;
    @Mock SectionRepository sectionRepository;
    @Mock SectionMapper sectionMapper;

    private SectionServiceImpl service;
    private Course course;
    private Section section;

    @BeforeEach
    void setUp() {
        service = new SectionServiceImpl(courseRepository, sectionRepository, sectionMapper,
                new CourseAccessPolicy((learnerId, courseId) -> false));
        course = Course.builder().courseId(UUID.randomUUID()).instructorId(INSTRUCTOR).title("C")
                .status(CourseStatus.DRAFT).build();
        section = Section.builder().sectionId(UUID.randomUUID()).title("S").displayOrder(1).build();
        course.addSection(section);
        lenient().when(courseRepository.findById(course.getCourseId())).thenReturn(Optional.of(course));
        lenient().when(sectionRepository.findById(section.getSectionId())).thenReturn(Optional.of(section));
    }

    @Test
    void ownerDeletesSection() {
        service.deleteSection(course.getCourseId(), section.getSectionId(), INSTRUCTOR);

        assertThat(course.getSections()).isEmpty();
        verify(courseRepository).save(course);
    }

    @Test
    void nonOwnerCannotDeleteSection() {
        assertThatThrownBy(() -> service.deleteSection(course.getCourseId(), section.getSectionId(), UUID.randomUUID()))
                .isInstanceOf(CourseAccessDeniedException.class);
        assertThat(course.getSections()).containsExactly(section);
        verify(courseRepository, never()).save(any());
    }

    @Test
    void sectionOfAnotherCourseIsNotFound() {
        // The caller owns this course, but the section belongs to someone else's course.
        Course other = Course.builder().courseId(UUID.randomUUID()).instructorId(UUID.randomUUID()).title("O").build();
        Section foreign = Section.builder().sectionId(UUID.randomUUID()).title("F").displayOrder(1).build();
        other.addSection(foreign);
        when(sectionRepository.findById(foreign.getSectionId())).thenReturn(Optional.of(foreign));

        assertThatThrownBy(() -> service.deleteSection(course.getCourseId(), foreign.getSectionId(), INSTRUCTOR))
                .isInstanceOf(SectionNotFoundException.class);
        assertThat(other.getSections()).containsExactly(foreign);
    }

    @Test
    void nonOwnerCannotCreateSection() {
        assertThatThrownBy(() -> service.createSection(course.getCourseId(), new CreateSectionRequestDto("New"),
                UUID.randomUUID()))
                .isInstanceOf(CourseAccessDeniedException.class);
        verify(sectionRepository, never()).save(any());
    }

    @Test
    void ownerGetsFullOutlineEvenForDraft() {
        when(sectionRepository.findByCourseCourseIdOrderByDisplayOrderAsc(course.getCourseId()))
                .thenReturn(List.of(section));

        service.getSectionsByCourseId(course.getCourseId(), INSTRUCTOR);

        verify(sectionMapper).toDtoList(List.of(section));
        verify(sectionMapper, never()).toPublicDtoList(anyList());
    }

    @Test
    void draftOutlineIsNotFoundForOthers() {
        assertThatThrownBy(() -> service.getSectionsByCourseId(course.getCourseId(), null))
                .isInstanceOf(CourseNotFoundException.class);
        assertThatThrownBy(() -> service.getSectionsByCourseId(course.getCourseId(), UUID.randomUUID()))
                .isInstanceOf(CourseNotFoundException.class);
    }

    @Test
    void publicOutlineOfPublishedCourseIsStripped() {
        course.setStatus(CourseStatus.PUBLISHED);
        when(sectionRepository.findByCourseCourseIdOrderByDisplayOrderAsc(course.getCourseId()))
                .thenReturn(List.of(section));

        service.getSectionsByCourseId(course.getCourseId(), null);

        verify(sectionMapper).toPublicDtoList(List.of(section));
        verify(sectionMapper, never()).toDtoList(anyList());
    }
}
