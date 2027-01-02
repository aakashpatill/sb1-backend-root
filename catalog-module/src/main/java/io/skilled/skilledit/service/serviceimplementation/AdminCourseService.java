package io.skilled.skilledit.service.serviceimplementation;

import io.skilled.skilledit.domain.Course;
import io.skilled.skilledit.dto.response.AdminCoursePage;
import io.skilled.skilledit.dto.response.AdminCourseResponse;
import io.skilled.skilledit.internal.CourseStatus;
import io.skilled.skilledit.repository.CourseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static io.skilled.skilledit.repository.CourseRepository.hasStatus;
import static io.skilled.skilledit.repository.CourseRepository.ownedBy;
import static io.skilled.skilledit.repository.CourseRepository.titleContains;

/** Every course in any status, for admins. */
@Service
@RequiredArgsConstructor
public class AdminCourseService {

    public static final int MAX_PAGE_SIZE = 100;

    private final CourseRepository courseRepository;

    /** Newest first. */
    @Transactional(readOnly = true)
    public AdminCoursePage search(@Nullable String q, @Nullable CourseStatus status, @Nullable UUID instructorId,
                                  int page, int size) {
        Specification<Course> spec = Specification.unrestricted();
        if (q != null && !q.isBlank()) {
            spec = spec.and(titleContains(q));
        }
        if (status != null) {
            spec = spec.and(hasStatus(status));
        }
        if (instructorId != null) {
            spec = spec.and(ownedBy(instructorId));
        }
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        return AdminCoursePage.of(courseRepository.findAll(spec, pageable).map(AdminCourseResponse::from));
    }
}
