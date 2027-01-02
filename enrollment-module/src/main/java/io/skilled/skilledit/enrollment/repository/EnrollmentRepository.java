package io.skilled.skilledit.enrollment.repository;

import io.skilled.skilledit.domain.Course;
import io.skilled.skilledit.enrollment.domain.Enrollment;
import io.skilled.skilledit.enrollment.domain.EnrollmentStatus;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EnrollmentRepository extends JpaRepository<Enrollment, UUID>, JpaSpecificationExecutor<Enrollment> {

    boolean existsByLearnerIdAndCourseIdAndStatus(UUID learnerId, UUID courseId, EnrollmentStatus status);

    Optional<Enrollment> findByLearnerIdAndCourseId(UUID learnerId, UUID courseId);

    List<Enrollment> findAllByLearnerIdOrderByRequestedAtDesc(UUID learnerId);

    static Specification<Enrollment> hasStatus(EnrollmentStatus status) {
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    static Specification<Enrollment> forCourse(UUID courseId) {
        return (root, query, cb) -> cb.equal(root.get("courseId"), courseId);
    }

    static Specification<Enrollment> forLearner(UUID learnerId) {
        return (root, query, cb) -> cb.equal(root.get("learnerId"), learnerId);
    }

    /** Enrollments in courses owned by {@code instructorId}. */
    static Specification<Enrollment> inCoursesOf(UUID instructorId) {
        return (root, query, cb) -> {
            Subquery<UUID> owned = query.subquery(UUID.class);
            var course = owned.from(Course.class);
            owned.select(course.get("courseId")).where(cb.equal(course.get("instructorId"), instructorId));
            return root.get("courseId").in(owned);
        };
    }
}
