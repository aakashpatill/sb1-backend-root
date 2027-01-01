package io.skilled.skilledit.repository;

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

    /** The lesson with its section and course, for playback access checks (one query). */
    @Query("select l from Lesson l join fetch l.section s join fetch s.course where l.lessonId = :lessonId")
    Optional<Lesson> findWithCourseByLessonId(@Param("lessonId") UUID lessonId);
}
