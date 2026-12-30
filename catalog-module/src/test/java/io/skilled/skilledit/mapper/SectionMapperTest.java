package io.skilled.skilledit.mapper;

import io.skilled.skilledit.domain.Lesson;
import io.skilled.skilledit.internal.LessonType;
import io.skilled.skilledit.internal.VideoStatus;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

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

    private static Lesson video(UUID id, VideoStatus status, String manifest) {
        return Lesson.builder().lessonId(id).lessonType(LessonType.VIDEO).title("v").displayOrder(1)
                .videoStatus(status).hlsManifestUrl(manifest).build();
    }
}
