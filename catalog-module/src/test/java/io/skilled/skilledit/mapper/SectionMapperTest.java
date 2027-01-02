package io.skilled.skilledit.mapper;

import io.skilled.skilledit.domain.Course;
import io.skilled.skilledit.domain.Lesson;
import io.skilled.skilledit.domain.Section;
import io.skilled.skilledit.dto.response.SectionResponseDto;
import io.skilled.skilledit.internal.LessonType;
import io.skilled.skilledit.internal.VideoStatus;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class SectionMapperTest {

    private final SectionMapper mapper = Mappers.getMapper(SectionMapper.class);

    @Test
    void readyVideoLessonGetsPlaybackUrl() {
        UUID id = UUID.randomUUID();
        Lesson lesson = video(id, VideoStatus.READY, "c/s/" + id + "/master.m3u8");

        assertThat(mapper.toLessonDto(lesson).hlsPlaybackUrl())
                .isEqualTo("/api/v1/lessons/" + id + "/hls/master.m3u8");
    }

    @Test
    void otherLessonsGetNoPlaybackUrl() {
        UUID id = UUID.randomUUID();
        assertThat(mapper.toLessonDto(video(id, VideoStatus.PROCESSING, null)).hlsPlaybackUrl()).isNull();
        assertThat(mapper.toLessonDto(video(id, VideoStatus.FAILED, null)).hlsPlaybackUrl()).isNull();
        assertThat(mapper.toLessonDto(video(id, VideoStatus.READY, " ")).hlsPlaybackUrl()).isNull();

        Lesson text = Lesson.builder().lessonId(id).lessonType(LessonType.TEXT).title("t").displayOrder(1).build();
        assertThat(mapper.toLessonDto(text).hlsPlaybackUrl()).isNull();
    }

    @Test
    void publicLessonHasNoPlaybackUrlOrTranscodeError() {
        UUID id = UUID.randomUUID();
        Lesson lesson = video(id, VideoStatus.READY, "c/s/" + id + "/master.m3u8");
        lesson.setTranscodeErrorMessage("boom");

        var dto = mapper.toPublicLessonDto(lesson);

        assertThat(dto.hlsPlaybackUrl()).isNull();
        assertThat(dto.transcodeErrorMessage()).isNull();
        assertThat(dto.lessonId()).isEqualTo(id);
        assertThat(dto.videoStatus()).isEqualTo(VideoStatus.READY);
    }

    @Test
    void publicSectionStripsEveryLesson() {
        UUID id = UUID.randomUUID();
        Course course = Course.builder().courseId(UUID.randomUUID()).build();
        Section section = Section.builder().sectionId(UUID.randomUUID()).course(course).title("S").displayOrder(1)
                .lessons(new ArrayList<>(List.of(video(id, VideoStatus.READY, "c/s/" + id + "/master.m3u8")))).build();

        assertThat(mapper.toDto(section).lessons().getFirst().hlsPlaybackUrl()).isNotNull();
        SectionResponseDto outline = mapper.toPublicDtoList(List.of(section)).getFirst();
        assertThat(outline.courseId()).isEqualTo(course.getCourseId());
        assertThat(outline.lessons()).singleElement()
                .satisfies(l -> assertThat(l.hlsPlaybackUrl()).isNull());
    }

    private static Lesson video(UUID id, VideoStatus status, String manifest) {
        return Lesson.builder().lessonId(id).lessonType(LessonType.VIDEO).title("v").displayOrder(1)
                .videoStatus(status).hlsManifestUrl(manifest).build();
    }
}
