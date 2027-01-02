package io.skilled.skilledit.enrollment.service;

import io.skilled.skilledit.domain.Course;
import io.skilled.skilledit.enrollment.access.EnrollmentApprovalPolicy;
import io.skilled.skilledit.enrollment.access.EnrollmentApprovalPolicy.ReviewScope;
import io.skilled.skilledit.enrollment.domain.Enrollment;
import io.skilled.skilledit.enrollment.domain.EnrollmentStatus;
import io.skilled.skilledit.enrollment.dto.EnrollmentResponse;
import io.skilled.skilledit.enrollment.exception.EnrollmentConflictException;
import io.skilled.skilledit.enrollment.exception.EnrollmentNotFoundException;
import io.skilled.skilledit.enrollment.repository.EnrollmentRepository;
import io.skilled.skilledit.enrollment.exception.EnrollmentAccessDeniedException;
import io.skilled.skilledit.exception.CourseAccessDeniedException;
import io.skilled.skilledit.exception.CourseNotFoundException;
import io.skilled.skilledit.internal.CourseStatus;
import io.skilled.skilledit.repository.CourseRepository;
import io.skilled.skilledit.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.UUID;

import static io.skilled.skilledit.enrollment.repository.EnrollmentRepository.forCourse;
import static io.skilled.skilledit.enrollment.repository.EnrollmentRepository.forLearner;
import static io.skilled.skilledit.enrollment.repository.EnrollmentRepository.hasStatus;
import static io.skilled.skilledit.enrollment.repository.EnrollmentRepository.inCoursesOf;

@Service
@RequiredArgsConstructor
public class EnrollmentService {

    private static final Sort OLDEST_FIRST = Sort.by("requestedAt").ascending();

    private final EnrollmentRepository enrollmentRepository;
    private final CourseRepository courseRepository;
    private final EnrollmentApprovalPolicy approvalPolicy;

    /**
     * Asks to join a published course. Any signed-in user may ask, whatever their roles, except the course's
     * own instructor. A rejected or revoked learner may ask again.
     */
    @Transactional
    public EnrollmentResponse request(UUID courseId, AuthenticatedUser learner) {
        Course course = courseRepository.findById(courseId)
                .filter(c -> c.getStatus() == CourseStatus.PUBLISHED)
                .orElseThrow(() -> new CourseNotFoundException(courseId));
        if (course.getInstructorId().equals(learner.userId())) {
            throw new EnrollmentConflictException("You teach this course; there is no need to enroll");
        }

        Enrollment enrollment = enrollmentRepository.findByLearnerIdAndCourseId(learner.userId(), courseId)
                .map(existing -> {
                    switch (existing.getStatus()) {
                        case PENDING -> throw new EnrollmentConflictException("Your enrollment request is already waiting for review");
                        case APPROVED -> throw new EnrollmentConflictException("You are already enrolled in this course");
                        case REJECTED, REVOKED -> existing.markRequested();
                    }
                    return existing;
                })
                .orElseGet(() -> Enrollment.request(learner.userId(), courseId));
        try {
            return EnrollmentResponse.from(enrollmentRepository.saveAndFlush(enrollment), course.getTitle());
        } catch (DataIntegrityViolationException e) {
            // Two parallel first requests: the unique (learner_id, course_id) constraint lets only one through
            throw new EnrollmentConflictException("Your enrollment request is already waiting for review");
        }
    }

    @Transactional(readOnly = true)
    public List<EnrollmentResponse> mine(UUID learnerId) {
        return withCourseTitles(enrollmentRepository.findAllByLearnerIdOrderByRequestedAtDesc(learnerId));
    }

    /** The review queue: every course for admins, own courses for instructors when they may review. */
    @Transactional(readOnly = true)
    public List<EnrollmentResponse> list(AuthenticatedUser reviewer, @Nullable EnrollmentStatus status,
                                         @Nullable UUID courseId, @Nullable UUID learnerId) {
        Specification<Enrollment> spec = switch (approvalPolicy.scopeForListing(reviewer)) {
            case ReviewScope.AllCourses ignored -> Specification.unrestricted();
            case ReviewScope.CoursesOf scope -> inCoursesOf(scope.instructorId());
        };
        if (status != null) {
            spec = spec.and(hasStatus(status));
        }
        if (courseId != null) {
            spec = spec.and(forCourse(courseId));
        }
        if (learnerId != null) {
            spec = spec.and(forLearner(learnerId));
        }
        return withCourseTitles(enrollmentRepository.findAll(spec, OLDEST_FIRST));
    }

    @Transactional
    public EnrollmentResponse approve(UUID enrollmentId, AuthenticatedUser reviewer) {
        Reviewed reviewed = loadForReview(enrollmentId, reviewer, EnrollmentStatus.PENDING);
        reviewed.enrollment().approve(reviewer.userId());
        return reviewed.response();
    }

    @Transactional
    public EnrollmentResponse reject(UUID enrollmentId, AuthenticatedUser reviewer, @Nullable String reason) {
        Reviewed reviewed = loadForReview(enrollmentId, reviewer, EnrollmentStatus.PENDING);
        reviewed.enrollment().reject(reviewer.userId(), trimToNull(reason));
        return reviewed.response();
    }

    /** Admins only: takes an {@code APPROVED} learner's access away. The learner may ask again. */
    @Transactional
    public EnrollmentResponse revoke(UUID enrollmentId, AuthenticatedUser admin, @Nullable String reason) {
        if (!admin.isAdmin()) {
            throw new EnrollmentAccessDeniedException("Only admins can revoke enrollments");
        }
        Reviewed reviewed = loadForReview(enrollmentId, admin, EnrollmentStatus.APPROVED);
        reviewed.enrollment().revoke(admin.userId(), trimToNull(reason));
        return reviewed.response();
    }

    private record Reviewed(Enrollment enrollment, Course course) {
        EnrollmentResponse response() {
            return EnrollmentResponse.from(enrollment, course.getTitle());
        }
    }

    private List<EnrollmentResponse> withCourseTitles(List<Enrollment> enrollments) {
        Set<UUID> courseIds = enrollments.stream().map(Enrollment::getCourseId).collect(Collectors.toSet());
        Map<UUID, String> titles = courseRepository.findAllById(courseIds).stream()
                .collect(Collectors.toMap(Course::getCourseId, Course::getTitle));
        return enrollments.stream().map(e -> EnrollmentResponse.from(e, titles.get(e.getCourseId()))).toList();
    }

    private static String trimToNull(@Nullable String reason) {
        return reason == null || reason.isBlank() ? null : reason.trim();
    }

    private Reviewed loadForReview(UUID enrollmentId, AuthenticatedUser reviewer, EnrollmentStatus required) {
        Enrollment enrollment = enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> new EnrollmentNotFoundException(enrollmentId));
        Course course = courseRepository.findById(enrollment.getCourseId())
                .orElseThrow(() -> new CourseNotFoundException(enrollment.getCourseId()));
        try {
            approvalPolicy.requireCanReview(reviewer, course);
        } catch (CourseAccessDeniedException e) {
            // Don't confirm to outsiders that the enrollment exists
            throw new EnrollmentNotFoundException(enrollmentId);
        }
        if (enrollment.getStatus() != required) {
            throw new EnrollmentConflictException(
                    "Only a " + required + " enrollment can be changed this way; this one is " + enrollment.getStatus());
        }
        return new Reviewed(enrollment, course);
    }
}
