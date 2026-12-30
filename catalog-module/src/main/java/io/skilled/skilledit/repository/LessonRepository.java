package io.skilled.skilledit.repository;

import io.skilled.skilledit.domain.Course;
import io.skilled.skilledit.domain.Lesson;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LessonRepository extends JpaRepository<Lesson, UUID> {
    List<Lesson> findBySectionSectionIdOrderByDisplayOrderAsc(UUID sectionId);

    boolean existsByRawVideoGcsUri(String rawVideoGcsUri);

    /** The course a lesson belongs to, for access checks. */
    @Query("select l.section.course from Lesson l where l.lessonId = :lessonId")
    Optional<Course> findCourseByLessonId(@Param("lessonId") UUID lessonId);
}
