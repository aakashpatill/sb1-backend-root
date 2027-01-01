package io.skilled.skilledit.service.serviceimplementation;

import io.skilled.skilledit.access.CourseAccessPolicy;
import io.skilled.skilledit.domain.Course;
import io.skilled.skilledit.domain.Section;
import io.skilled.skilledit.dto.request.CreateSectionRequestDto;
import io.skilled.skilledit.dto.response.SectionResponseDto;
import io.skilled.skilledit.exception.CourseNotFoundException;
import io.skilled.skilledit.exception.DuplicateSectionTitleException;
import io.skilled.skilledit.exception.SectionNotFoundException;
import io.skilled.skilledit.mapper.SectionMapper;
import io.skilled.skilledit.repository.CourseRepository;
import io.skilled.skilledit.repository.SectionRepository;
import io.skilled.skilledit.service.serviceinterface.SectionService;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SectionServiceImpl implements SectionService {

    private final CourseRepository courseRepository;
    private final SectionRepository sectionRepository;
    private final SectionMapper sectionMapper;
    private final CourseAccessPolicy courseAccessPolicy;

    @Override
    @Transactional
    public SectionResponseDto createSection(UUID courseId, CreateSectionRequestDto requestDto, UUID instructorId) {
        // 1. Find aggregate parent
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new CourseNotFoundException(courseId));
        courseAccessPolicy.requireOwner(course, instructorId);

        if(sectionRepository.existsByCourseCourseIdAndTitleIgnoreCase(courseId, requestDto.title().trim())) {
            throw new DuplicateSectionTitleException(requestDto.title());
        }
        // 2. Map and calculate Next display order
        Section section = sectionMapper.toEntity(requestDto);
        int nextOrder = course.getSections().size() + 1;
        section.setDisplayOrder(nextOrder);

        course.addSection(section);

        Section saved = sectionRepository.save(section);

        return sectionMapper.toDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SectionResponseDto> getSectionsByCourseId(UUID courseId, @Nullable UUID viewerId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new CourseNotFoundException(courseId));
        courseAccessPolicy.requirePubliclyVisible(course, viewerId);

        List<Section> sections = sectionRepository.findByCourseCourseIdOrderByDisplayOrderAsc(courseId);
        // Only the owner gets playback URLs and transcode errors; enrolled learners use getCourseContent.
        return courseAccessPolicy.isOwner(course, viewerId)
                ? sectionMapper.toDtoList(sections)
                : sectionMapper.toPublicDtoList(sections);
    }

    @Override
    @Transactional
    public void deleteSection(UUID courseId, UUID sectionId, UUID instructorId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new CourseNotFoundException(courseId));
        courseAccessPolicy.requireOwner(course, instructorId);

        // A section of another course is reported as not found, whoever owns that course.
        Section section = sectionRepository.findById(sectionId)
                .filter(s -> s.getCourse() != null && courseId.equals(s.getCourse().getCourseId()))
                .orElseThrow(() -> new SectionNotFoundException(sectionId));

        course.removeSection(section);
        courseRepository.save(course);
    }
}
