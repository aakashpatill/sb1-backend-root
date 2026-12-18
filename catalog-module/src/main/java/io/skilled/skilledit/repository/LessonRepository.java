package io.skilled.skilledit.repository;

import io.skilled.skilledit.domain.Lesson;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface LessonRepository extends JpaRepository<Lesson, UUID> {
    List<Lesson> findBySectionSectionIdOrderByDisplayOrderAsc(UUID sectionId);

    boolean existsByRawVideoGcsUri(String rawVideoGcsUri);
}
