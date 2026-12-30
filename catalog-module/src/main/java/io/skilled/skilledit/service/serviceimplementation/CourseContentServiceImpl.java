package io.skilled.skilledit.service.serviceimplementation;

import io.skilled.skilledit.access.CourseAccessPolicy;
import io.skilled.skilledit.access.CourseViewer;
import io.skilled.skilledit.domain.Course;
import io.skilled.skilledit.dto.response.CourseContentDto;
import io.skilled.skilledit.exception.CourseNotFoundException;
import io.skilled.skilledit.mapper.CourseContentMapper;
import io.skilled.skilledit.repository.CourseRepository;
import io.skilled.skilledit.service.serviceinterface.CourseContentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CourseContentServiceImpl implements CourseContentService {

    private final CourseRepository courseRepository;
    private final CourseAccessPolicy courseAccessPolicy;
    private final CourseContentMapper courseContentMapper;

    @Override
    @Transactional(readOnly = true)
    public CourseContentDto getCourseContent(UUID courseId, CourseViewer viewer) {
        Course course = courseRepository.findWithContentByCourseId(courseId)
                .orElseThrow(() -> new CourseNotFoundException(courseId));
        courseAccessPolicy.requireCanView(course, viewer);
        return courseContentMapper.toDto(course, viewer.isInstructor());
    }
}
