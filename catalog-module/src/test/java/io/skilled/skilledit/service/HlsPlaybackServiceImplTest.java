package io.skilled.skilledit.service;

import io.skilled.skilledit.access.CourseAccessPolicy;
import io.skilled.skilledit.domain.Course;
import io.skilled.skilledit.domain.Lesson;
import io.skilled.skilledit.domain.Section;
import io.skilled.skilledit.exception.CourseAccessDeniedException;
import io.skilled.skilledit.exception.CourseNotFoundException;
import io.skilled.skilledit.exception.LessonNotFoundException;
import io.skilled.skilledit.internal.CourseStatus;
import io.skilled.skilledit.internal.LessonType;
import io.skilled.skilledit.internal.VideoStatus;
import io.skilled.skilledit.properties.GcpStorageProperties;
import io.skilled.skilledit.repository.LessonRepository;
import io.skilled.skilledit.service.serviceimplementation.HlsPlaybackServiceImpl;
import io.skilled.skilledit.service.serviceinterface.VideoStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HlsPlaybackServiceImplTest {

    private static final UUID LESSON_ID = UUID.randomUUID();
    private static final UUID INSTRUCTOR_ID = UUID.randomUUID();
    private static final UUID OWNER = INSTRUCTOR_ID;
    private static final String BASE = "c/s/" + LESSON_ID + "/";

    private static final String MASTER = """
            #EXTM3U
            #EXT-X-STREAM-INF:BANDWIDTH=2000000,RESOLUTION=1280x720
            720p/index.m3u8
            #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="aud",URI="audio/index.m3u8"
            """;

    private static final String VARIANT = """
            #EXTM3U
            #EXT-X-MAP:URI="init.mp4"
            #EXTINF:6.0,
            seg_000.m4s
            #EXTINF:6.0,
            ../shared/seg_001.ts
            #EXT-X-ENDLIST
            """;

    @Mock
    private LessonRepository lessonRepository;
    @Mock
    private VideoStorageService videoStorageService;

    private HlsPlaybackServiceImpl service;
    private Lesson lesson;
    private Course course;
    private boolean enrolled;

    @BeforeEach
    void setUp() {
        service = new HlsPlaybackServiceImpl(lessonRepository, videoStorageService,
                new CourseAccessPolicy((learnerId, courseId) -> enrolled), new GcpStorageProperties());
        course = Course.builder().courseId(UUID.randomUUID()).instructorId(INSTRUCTOR_ID).status(CourseStatus.DRAFT).build();
        Section section = Section.builder().sectionId(UUID.randomUUID()).course(course).build();
        lesson = Lesson.builder().lessonId(LESSON_ID).section(section).lessonType(LessonType.VIDEO)
                .videoStatus(VideoStatus.READY).hlsManifestUrl(BASE + "master.m3u8").build();
        lenient().when(lessonRepository.findWithCourseByLessonId(LESSON_ID)).thenReturn(Optional.of(lesson));
        lenient().when(videoStorageService.signHlsReadUrl(anyString()))
                .thenAnswer(inv -> "https://signed/" + inv.getArgument(0));
    }

    @Test
    void masterPlaylistKeepsPlaylistLinksRelative() {
        when(videoStorageService.readHlsObject(BASE + "master.m3u8")).thenReturn(bytes(MASTER));

        String rendered = service.renderPlaylist(LESSON_ID, "/master.m3u8", OWNER);

        assertThat(rendered).isEqualTo(MASTER);
        verify(videoStorageService, never()).signHlsReadUrl(anyString());
    }

    @Test
    void variantPlaylistSignsSegmentsAndInitSegment() {
        when(videoStorageService.readHlsObject(BASE + "720p/index.m3u8")).thenReturn(bytes(VARIANT));

        String rendered = service.renderPlaylist(LESSON_ID, "/720p/index.m3u8", OWNER);

        assertThat(rendered)
                .contains("#EXT-X-MAP:URI=\"https://signed/" + BASE + "720p/init.mp4\"")
                .contains("\nhttps://signed/" + BASE + "720p/seg_000.m4s\n")
                .contains("\nhttps://signed/" + BASE + "shared/seg_001.ts\n")
                .contains("#EXTINF:6.0,")
                .endsWith("#EXT-X-ENDLIST\n");
    }

    @Test
    void secondRequestIsServedFromCache() {
        when(videoStorageService.readHlsObject(BASE + "720p/index.m3u8")).thenReturn(bytes(VARIANT));

        String first = service.renderPlaylist(LESSON_ID, "/720p/index.m3u8", OWNER);
        String second = service.renderPlaylist(LESSON_ID, "720p/index.m3u8", OWNER);

        assertThat(second).isEqualTo(first);
        verify(videoStorageService, times(1)).readHlsObject(BASE + "720p/index.m3u8");
        verify(videoStorageService, times(3)).signHlsReadUrl(anyString());
        // Access is checked per request, so the lesson is loaded each time; only the rendering is cached.
        verify(lessonRepository, times(2)).findWithCourseByLessonId(LESSON_ID);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/../other/master.m3u8", "/720p/seg_000.ts", "/", "/a\\b.m3u8", "/720p//index.m3u8"})
    void rejectsPathsOutsideLessonOrNotPlaylists(String path) {
        assertThatThrownBy(() -> service.renderPlaylist(LESSON_ID, path, OWNER))
                .isInstanceOf(IllegalArgumentException.class);
        verify(videoStorageService, never()).readHlsObject(anyString());
    }

    @Test
    void lessonNotReadyIsNotFound() {
        lesson.setVideoStatus(VideoStatus.PROCESSING);

        assertThatThrownBy(() -> service.renderPlaylist(LESSON_ID, "/master.m3u8", OWNER))
                .isInstanceOf(LessonNotFoundException.class);
    }

    @Test
    void segmentLinkEscapingLessonFolderIsRefused() {
        when(videoStorageService.readHlsObject(BASE + "master.m3u8"))
                .thenReturn(bytes("#EXTM3U\n#EXTINF:6.0,\n../../../secret.ts\n"));

        assertThatThrownBy(() -> service.renderPlaylist(LESSON_ID, "/master.m3u8", OWNER))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void cacheLongerThanSignedUrlsIsRejected() {
        GcpStorageProperties props = new GcpStorageProperties();
        props.getStorage().setHlsPlaylistCacheMinutes(60);
        props.getStorage().setReadUrlDurationMinutes(60);

        assertThatThrownBy(() -> new HlsPlaybackServiceImpl(lessonRepository, videoStorageService,
                new CourseAccessPolicy((learnerId, courseId) -> true), props))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void accessIsCheckedEvenWhenPlaylistIsCached() {
        when(videoStorageService.readHlsObject(BASE + "master.m3u8")).thenReturn(bytes(MASTER));
        service.renderPlaylist(LESSON_ID, "/master.m3u8", OWNER);

        assertThatThrownBy(() -> service.renderPlaylist(LESSON_ID, "/master.m3u8", UUID.randomUUID()))
                .isInstanceOf(CourseNotFoundException.class); // course is still a draft
        assertThatThrownBy(() -> service.renderPlaylist(LESSON_ID, "/master.m3u8", null))
                .isInstanceOf(CourseNotFoundException.class);
        course.setStatus(CourseStatus.PUBLISHED);
        assertThatThrownBy(() -> service.renderPlaylist(LESSON_ID, "/master.m3u8", UUID.randomUUID()))
                .isInstanceOf(CourseAccessDeniedException.class); // not enrolled
        assertThatThrownBy(() -> service.renderPlaylist(LESSON_ID, "/master.m3u8", null))
                .isInstanceOf(CourseAccessDeniedException.class); // anonymous, not a preview lesson
        verify(videoStorageService, times(1)).readHlsObject(BASE + "master.m3u8");
    }

    @Test
    void enrolledLearnerCanPlayPublishedCourse() {
        course.setStatus(CourseStatus.PUBLISHED);
        enrolled = true;
        when(videoStorageService.readHlsObject(BASE + "master.m3u8")).thenReturn(bytes(MASTER));

        assertThat(service.renderPlaylist(LESSON_ID, "/master.m3u8", UUID.randomUUID()))
                .isEqualTo(MASTER);
    }

    @Test
    void anonymousCanPlayPreviewLessonOfPublishedCourse() {
        course.setStatus(CourseStatus.PUBLISHED);
        lesson.setIsPreview(true);
        when(videoStorageService.readHlsObject(BASE + "master.m3u8")).thenReturn(bytes(MASTER));

        assertThat(service.renderPlaylist(LESSON_ID, "/master.m3u8", null)).isEqualTo(MASTER);
    }

    @Test
    void unknownLessonIsNotFound() {
        UUID unknown = UUID.randomUUID();
        when(lessonRepository.findWithCourseByLessonId(unknown)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.renderPlaylist(unknown, "/master.m3u8", OWNER))
                .isInstanceOf(LessonNotFoundException.class);
    }

    private static byte[] bytes(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }
}
