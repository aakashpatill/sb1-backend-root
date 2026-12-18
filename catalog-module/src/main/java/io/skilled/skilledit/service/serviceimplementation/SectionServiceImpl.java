package io.skilled.skilledit.service.serviceimplementation;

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

    @Override
    @Transactional
    public SectionResponseDto createSection(UUID courseId, CreateSectionRequestDto requestDto) {
        // 1. Find aggregate parent
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new CourseNotFoundException(courseId));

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
    public List<SectionResponseDto> getSectionsByCourseId(UUID courseId) {
        if (!courseRepository.existsById(courseId)){
            throw new CourseNotFoundException(courseId);
        }
        List<Section> sections = sectionRepository.findByCourseCourseIdOrderByDisplayOrderAsc(courseId);
        return sectionMapper.toDtoList(sections);
    }

    @Override
    public void deleteSection(UUID courseId, UUID sectionId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new CourseNotFoundException(courseId));

        Section section = sectionRepository.findById(sectionId)
                .orElseThrow(() -> new SectionNotFoundException(sectionId));

        course.removeSection(section);
        courseRepository.save(course);
    }
}
