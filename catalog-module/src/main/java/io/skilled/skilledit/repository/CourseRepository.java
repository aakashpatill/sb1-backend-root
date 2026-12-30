package io.skilled.skilledit.repository;

import io.skilled.skilledit.domain.Course;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CourseRepository extends JpaRepository<Course, UUID> {
    boolean existsBySlug(String slug);
    boolean existsByTitleIgnoreCase(String title);
    Optional<Course> findBySlug(String slug);

    /**
     * Course with its category and sections in one query. Only one List can be fetch-joined
     * (MultipleBagFetchException), so lessons and quiz data load in batches via @BatchSize.
     */
    @EntityGraph(attributePaths = {"category", "sections"})
    Optional<Course> findWithContentByCourseId(UUID courseId);
}
