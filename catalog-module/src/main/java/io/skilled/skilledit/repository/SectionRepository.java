package io.skilled.skilledit.repository;

import io.skilled.skilledit.domain.Section;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SectionRepository extends JpaRepository<Section, UUID> {
    List<Section> findByCourseCourseIdOrderByDisplayOrderAsc(UUID courseId);
    boolean existsByCourseCourseIdAndTitleIgnoreCase(UUID courseId, String title);
}
