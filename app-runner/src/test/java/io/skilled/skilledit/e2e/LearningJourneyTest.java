package io.skilled.skilledit.e2e;

import io.skilled.skilledit.IntegrationTestSupport;
import io.skilled.skilledit.domain.Lesson;
import io.skilled.skilledit.internal.LessonType;
import io.skilled.skilledit.internal.VideoStatus;
import io.skilled.skilledit.repository.LessonRepository;
import io.skilled.skilledit.repository.SectionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The whole product path with real sign-ups and tokens: instructor approval, authoring, publishing,
 * enrollment review and HLS playback. Storage is mocked; the lesson is stored READY directly, standing in
 * for the transcoder.
 */
class LearningJourneyTest extends IntegrationTestSupport {

    private static final String MASTER = "#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=800000\n720p/index.m3u8";

    @Autowired
    private SectionRepository sectionRepository;
    @Autowired
    private LessonRepository lessonRepository;

    @Test
    void fromSignUpToStreaming() throws Exception {
        // 1. Admin from the bootstrap email
        Session admin = admin();
        assertThat(admin.body().path("user").path("roles").toString()).contains("ADMIN");

        // 2. Instructor applies with the checkbox and cannot author yet
        Session instructor = register(uniqueEmail(), true);
        mockMvc.perform(auth(json(post("/api/v1/courses"), Map.of("title", "x", "categoryId", UUID.randomUUID())),
                        instructor.bearer()))
                .andExpect(status().isForbidden());

        // 3. Admin approves; 4. a refresh picks up the role
        mockMvc.perform(auth(post("/api/v1/admin/instructors/" + instructor.userId() + "/approve"), admin.bearer()))
                .andExpect(status().isOk());
        instructor = refresh(instructor);
        assertThat(instructor.body().path("user").path("roles").toString()).contains("INSTRUCTOR");

        // 5. Admin defines the category, the instructor authors the course
        UUID categoryId = createCategory();
        UUID courseId = createCourse(instructor.bearer(), categoryId);
        UUID sectionId = createSection(instructor.bearer(), courseId);
        UUID lessonId = storeReadyVideoLesson(sectionId, false);
        UUID previewId = storeReadyVideoLesson(sectionId, true);
        mockMvc.perform(auth(post("/api/v1/courses/" + courseId + "/publish"), instructor.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"));

        when(videoStorageService.readHlsObject(anyString())).thenReturn(MASTER.getBytes(StandardCharsets.UTF_8));

        // 6. Anyone can play the preview lesson; the rest needs enrollment
        mockMvc.perform(get(playlist(previewId))).andExpect(status().isOk());
        Session learner = register(uniqueEmail(), false);
        mockMvc.perform(auth(get(playlist(lessonId)), learner.bearer())).andExpect(status().isForbidden());
        mockMvc.perform(auth(get("/api/v1/courses/" + courseId + "/content"), learner.bearer()))
                .andExpect(status().isForbidden());
        // Public listing never carries playback URLs
        mockMvc.perform(get("/api/v1/courses/" + courseId + "/sections"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].lessons[0].hlsPlaybackUrl").doesNotExist());

        // 7. Learner asks, admin approves
        UUID enrollmentId = enroll(learner, courseId);
        mockMvc.perform(auth(post("/api/v1/enrollments/" + enrollmentId + "/approve"), admin.bearer()))
                .andExpect(status().isOk());

        // 8. Learner sees the content and streams
        mockMvc.perform(auth(get("/api/v1/courses/" + courseId + "/content"), learner.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sections[0].lessons[*].hlsPlaybackUrl").isNotEmpty());
        mockMvc.perform(auth(get(playlist(lessonId)), learner.bearer()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("720p/index.m3u8")));

        // 9. Dual role: the instructor enrolls in another instructor's course and streams it
        Session otherInstructor = register(uniqueEmail(), true);
        mockMvc.perform(auth(post("/api/v1/admin/instructors/" + otherInstructor.userId() + "/approve"), admin.bearer()))
                .andExpect(status().isOk());
        otherInstructor = refresh(otherInstructor);
        mockMvc.perform(auth(get(playlist(lessonId)), otherInstructor.bearer())).andExpect(status().isForbidden());
        UUID dualEnrollment = enroll(otherInstructor, courseId);
        mockMvc.perform(auth(post("/api/v1/enrollments/" + dualEnrollment + "/approve"), admin.bearer()))
                .andExpect(status().isOk());
        mockMvc.perform(auth(get(playlist(lessonId)), otherInstructor.bearer())).andExpect(status().isOk());

        // 10. With instructor approval off, the course's instructor cannot see the review queue
        mockMvc.perform(auth(get("/api/v1/enrollments"), instructor.bearer())).andExpect(status().isForbidden());

        // The owner always streams, without enrolling
        mockMvc.perform(auth(get(playlist(lessonId)), instructor.bearer())).andExpect(status().isOk());
    }

    private UUID enroll(Session session, UUID courseId) throws Exception {
        MvcResult result = mockMvc.perform(auth(post("/api/v1/courses/" + courseId + "/enrollments"), session.bearer()))
                .andExpect(status().isCreated())
                .andReturn();
        return UUID.fromString(body(result).path("enrollmentId").asString());
    }

    private UUID storeReadyVideoLesson(UUID sectionId, boolean preview) {
        Lesson lesson = Lesson.builder()
                .section(sectionRepository.findById(sectionId).orElseThrow())
                .title(preview ? "Preview" : "Lesson")
                .lessonType(LessonType.VIDEO)
                .displayOrder(preview ? 2 : 1)
                .isPreview(preview)
                .videoStatus(VideoStatus.READY)
                .hlsManifestUrl("hls/" + sectionId + "/" + UUID.randomUUID() + "/master.m3u8")
                .build();
        return lessonRepository.save(lesson).getLessonId();
    }

    private static String playlist(UUID lessonId) {
        return "/api/v1/lessons/" + lessonId + "/hls/master.m3u8";
    }
}
