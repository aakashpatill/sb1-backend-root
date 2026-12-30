package io.skilled.skilledit.mapper;

import tools.jackson.databind.json.JsonMapper;
import io.skilled.skilledit.domain.Category;
import io.skilled.skilledit.domain.Course;
import io.skilled.skilledit.domain.Lesson;
import io.skilled.skilledit.domain.QuizOption;
import io.skilled.skilledit.domain.QuizQuestion;
import io.skilled.skilledit.domain.Section;
import io.skilled.skilledit.dto.response.CourseContentDto;
import io.skilled.skilledit.dto.response.LessonContentDto;
import io.skilled.skilledit.internal.CourseStatus;
import io.skilled.skilledit.internal.LessonType;
import io.skilled.skilledit.internal.VideoStatus;
import io.skilled.skilledit.service.serviceinterface.StorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CourseContentMapperTest {

    private final StorageService storageService = mock(StorageService.class);
    private final CourseContentMapper mapper = new CourseContentMapper(storageService);

    private Course course;
    private Lesson readyVideo;
    private Lesson processingVideo;
    private Lesson text;
    private Lesson quiz;

    @BeforeEach
    void setUp() {
        when(storageService.generateThumbnailReadUrl("thumbnails/a.jpg")).thenReturn("https://signed/a.jpg");

        course = Course.builder().courseId(UUID.randomUUID()).title("C").slug("c").status(CourseStatus.DRAFT)
                .thumbnailUrl("thumbnails/a.jpg").category(category("Web")).build();
        Section section = Section.builder().sectionId(UUID.randomUUID()).title("S").displayOrder(1).build();
        course.addSection(section);

        UUID videoId = UUID.randomUUID();
        readyVideo = Lesson.builder().lessonId(videoId).title("v").lessonType(LessonType.VIDEO).displayOrder(1)
                .videoStatus(VideoStatus.READY).hlsManifestUrl("c/s/" + videoId + "/master.m3u8").durationSeconds(100)
                .transcodeErrorMessage("should not leak").build();
        processingVideo = Lesson.builder().lessonId(UUID.randomUUID()).title("p").lessonType(LessonType.VIDEO)
                .displayOrder(2).videoStatus(VideoStatus.PROCESSING).build();
        text = Lesson.builder().lessonId(UUID.randomUUID()).title("t").lessonType(LessonType.TEXT).displayOrder(3)
                .bodyText("hello").youtubeUrl("https://youtube/ignored").durationMinutes(2).build();
        quiz = Lesson.builder().lessonId(UUID.randomUUID()).title("q").lessonType(LessonType.QUIZ).displayOrder(4).build();
        QuizQuestion second = QuizQuestion.builder().questionId(UUID.randomUUID()).questionText("Q2").questionType("MCQ").displayOrder(2).build();
        QuizQuestion first = QuizQuestion.builder().questionId(UUID.randomUUID()).questionText("Q1").questionType("MCQ").displayOrder(1).build();
        first.addOption(QuizOption.builder().optionId(UUID.randomUUID()).optionText("right").isCorrect(true).build());
        first.addOption(QuizOption.builder().optionId(UUID.randomUUID()).optionText("wrong").isCorrect(false).build());
        quiz.addQuizQuestion(second);
        quiz.addQuizQuestion(first);

        section.addLesson(readyVideo);
        section.addLesson(processingVideo);
        section.addLesson(text);
        section.addLesson(quiz);
    }

    private static Category category(String name) {
        Category category = new Category();
        category.setCategoryName(name);
        return category;
    }

    @Test
    void mapsCourseTotalsAndDetails() {
        CourseContentDto dto = mapper.toDto(course, true);

        assertThat(dto.preview()).isTrue();
        assertThat(dto.thumbnailUrl()).isEqualTo("https://signed/a.jpg");
        assertThat(dto.categoryName()).isEqualTo("Web");
        assertThat(dto.totalSections()).isEqualTo(1);
        assertThat(dto.totalLessons()).isEqualTo(4);
        assertThat(dto.totalDurationSeconds()).isEqualTo(100 + 120);
        assertThat(mapper.toDto(course, false).preview()).isFalse();
    }

    @Test
    void onlyTheFieldForTheLessonTypeIsSet() {
        List<LessonContentDto> lessons = mapper.toDto(course, true).sections().getFirst().lessons();

        LessonContentDto video = lessons.get(0);
        assertThat(video.available()).isTrue();
        assertThat(video.hlsPlaybackUrl()).isEqualTo("/api/v1/lessons/" + readyVideo.getLessonId() + "/hls/master.m3u8");
        assertThat(video.bodyText()).isNull();
        assertThat(video.quizQuestions()).isNull();

        LessonContentDto processing = lessons.get(1);
        assertThat(processing.available()).isFalse();
        assertThat(processing.hlsPlaybackUrl()).isNull();

        LessonContentDto textDto = lessons.get(2);
        assertThat(textDto.available()).isTrue();
        assertThat(textDto.bodyText()).isEqualTo("hello");
        assertThat(textDto.youtubeUrl()).isNull();
        assertThat(textDto.durationSeconds()).isEqualTo(120);
    }

    @Test
    void quizIsOrderedAndNeverExposesCorrectAnswers() {
        LessonContentDto quizDto = mapper.toDto(course, false).sections().getFirst().lessons().get(3);

        assertThat(quizDto.quizQuestions()).extracting("questionText").containsExactly("Q1", "Q2");
        assertThat(quizDto.quizQuestions().getFirst().options()).extracting("optionText").containsExactly("right", "wrong");

        String json = JsonMapper.builder().build().writeValueAsString(mapper.toDto(course, false));
        assertThat(json).doesNotContain("isCorrect").doesNotContain("correct\"")
                .doesNotContain("should not leak").doesNotContain("videoStatus");
    }
}
