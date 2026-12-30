package io.skilled.skilledit.mapper;

import io.skilled.skilledit.domain.Course;
import io.skilled.skilledit.domain.Lesson;
import io.skilled.skilledit.domain.QuizOption;
import io.skilled.skilledit.domain.QuizQuestion;
import io.skilled.skilledit.domain.Section;
import io.skilled.skilledit.dto.response.CourseContentDto;
import io.skilled.skilledit.dto.response.LessonContentDto;
import io.skilled.skilledit.dto.response.QuizOptionContentDto;
import io.skilled.skilledit.dto.response.QuizQuestionContentDto;
import io.skilled.skilledit.dto.response.SectionContentDto;
import io.skilled.skilledit.internal.LessonType;
import io.skilled.skilledit.service.serviceinterface.HlsPlaybackService;
import io.skilled.skilledit.service.serviceinterface.StorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

/**
 * Builds the learner view of a course. Hand-written rather than MapStruct: most fields depend on the
 * lesson type, and authoring-only data (video status, transcode errors, correct quiz answers) must
 * never leak, which is easier to see when every field is listed explicitly.
 */
@Component
@RequiredArgsConstructor
public class CourseContentMapper {

    private final StorageService storageService;

    public CourseContentDto toDto(Course course, boolean preview) {
        List<SectionContentDto> sections = course.getSections().stream().map(this::toSectionDto).toList();
        List<LessonContentDto> lessons = sections.stream().flatMap(s -> s.lessons().stream()).toList();
        long totalDurationSeconds = lessons.stream()
                .map(LessonContentDto::durationSeconds)
                .filter(d -> d != null)
                .mapToLong(Integer::longValue)
                .sum();

        return new CourseContentDto(
                course.getCourseId(),
                course.getTitle(),
                course.getShortDescription(),
                course.getDescription(),
                course.getSlug(),
                storageService.generateThumbnailReadUrl(course.getThumbnailUrl()),
                course.getCategory() != null ? course.getCategory().getCategoryName() : null,
                course.getStatus(),
                preview,
                sections.size(),
                lessons.size(),
                totalDurationSeconds,
                sections);
    }

    SectionContentDto toSectionDto(Section section) {
        return new SectionContentDto(
                section.getSectionId(),
                section.getTitle(),
                section.getDisplayOrder(),
                section.getLessons().stream().map(this::toLessonDto).toList());
    }

    LessonContentDto toLessonDto(Lesson lesson) {
        boolean video = lesson.getLessonType() == LessonType.VIDEO;
        String hlsPlaybackUrl = HlsPlaybackService.playbackPathIfPlayable(lesson);
        boolean available = !video || hlsPlaybackUrl != null;

        return new LessonContentDto(
                lesson.getLessonId(),
                lesson.getTitle(),
                lesson.getLessonType(),
                lesson.getDisplayOrder(),
                durationSeconds(lesson),
                Boolean.TRUE.equals(lesson.getIsPreview()),
                available,
                hlsPlaybackUrl,
                switch (lesson.getLessonType()) { case TEXT -> lesson.getBodyText(); default -> null; },
                switch (lesson.getLessonType()) { case YOUTUBE -> lesson.getYoutubeUrl(); default -> null; },
                switch (lesson.getLessonType()) {
                    case QUIZ -> lesson.getQuizQuestions().stream()
                            .sorted(Comparator.comparing(QuizQuestion::getDisplayOrder,
                                    Comparator.nullsLast(Comparator.naturalOrder())))
                            .map(CourseContentMapper::toQuestionDto)
                            .toList();
                    default -> null;
                });
    }

    /** Videos report seconds after transcoding; other lessons only have the author's estimate in minutes. */
    private static Integer durationSeconds(Lesson lesson) {
        if (lesson.getDurationSeconds() != null) {
            return lesson.getDurationSeconds();
        }
        Integer minutes = lesson.getDurationMinutes();
        return minutes != null && minutes > 0 ? minutes * 60 : null;
    }

    private static QuizQuestionContentDto toQuestionDto(QuizQuestion question) {
        return new QuizQuestionContentDto(
                question.getQuestionId(),
                question.getQuestionText(),
                question.getQuestionType(),
                question.getDisplayOrder(),
                question.getOptions().stream().map(CourseContentMapper::toOptionDto).toList());
    }

    // isCorrect is deliberately not mapped: learners must not see the answers.
    private static QuizOptionContentDto toOptionDto(QuizOption option) {
        return new QuizOptionContentDto(option.getOptionId(), option.getOptionText());
    }
}
