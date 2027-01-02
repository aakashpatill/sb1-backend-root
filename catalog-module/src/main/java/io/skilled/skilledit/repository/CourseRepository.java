package io.skilled.skilledit.repository;

import io.skilled.skilledit.domain.Course;
import org.springframework.data.jpa.repository.EntityGraph;
import io.skilled.skilledit.internal.CourseStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface CourseRepository extends JpaRepository<Course, UUID>, JpaSpecificationExecutor<Course> {
    boolean existsBySlug(String slug);
    boolean existsByTitleIgnoreCase(String title);
    Optional<Course> findBySlug(String slug);

    /**
     * Course with its category and sections in one query. Only one List can be fetch-joined
     * (MultipleBagFetchException), so lessons and quiz data load in batches via @BatchSize.
     */
    @EntityGraph(attributePaths = {"category", "sections"})
    Optional<Course> findWithContentByCourseId(UUID courseId);

    /** Admin listing; the category is fetched with each course. */
    @Override
    @EntityGraph(attributePaths = "category")
    Page<Course> findAll(Specification<Course> spec, Pageable pageable);

    static Specification<Course> hasStatus(CourseStatus status) {
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    static Specification<Course> ownedBy(UUID instructorId) {
        return (root, query, cb) -> cb.equal(root.get("instructorId"), instructorId);
    }

    /** Title contains {@code text}, case ignored. */
    static Specification<Course> titleContains(String text) {
        String pattern = "%" + text.trim().toLowerCase(java.util.Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        return (root, query, cb) -> cb.like(cb.lower(root.get("title")), pattern, '\\');
    }
}
