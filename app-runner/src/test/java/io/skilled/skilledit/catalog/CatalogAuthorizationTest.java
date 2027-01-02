package io.skilled.skilledit.catalog;

import io.skilled.skilledit.IntegrationTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static io.skilled.skilledit.security.PlatformRole.INSTRUCTOR;
import static io.skilled.skilledit.security.PlatformRole.LEARNER;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Ownership and visibility rules of the catalog endpoints, with the caller taken from the access token. */
class CatalogAuthorizationTest extends IntegrationTestSupport {

    private String owner;
    private String otherInstructor;
    private UUID courseId;
    private UUID sectionId;

    @BeforeEach
    void setUp() throws Exception {
        owner = bearer(UUID.randomUUID(), INSTRUCTOR);
        otherInstructor = bearer(UUID.randomUUID(), INSTRUCTOR);
        courseId = createCourse(owner, createCategory());
        sectionId = createSection(owner, courseId);
    }

    @Test
    void createdCourseBelongsToTheCaller() throws Exception {
        mockMvc.perform(auth(get("/api/v1/courses/" + courseId), owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT"));
    }

    @Test
    void draftIsHiddenFromEveryoneButTheOwner() throws Exception {
        mockMvc.perform(get("/api/v1/courses/" + courseId)).andExpect(status().isNotFound());
        mockMvc.perform(auth(get("/api/v1/courses/" + courseId), otherInstructor)).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/courses/" + courseId + "/sections")).andExpect(status().isNotFound());
        mockMvc.perform(auth(get("/api/v1/courses/" + courseId + "/sections"), owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].sectionId").value(sectionId.toString()));
    }

    @Test
    void onlyTheOwnerChangesTheCurriculum() throws Exception {
        mockMvc.perform(auth(json(post("/api/v1/courses/" + courseId + "/sections"), Map.of("title", "Hijack")), otherInstructor))
                .andExpect(status().isForbidden());
        mockMvc.perform(auth(delete("/api/v1/courses/" + courseId + "/sections/" + sectionId), otherInstructor))
                .andExpect(status().isForbidden());
        mockMvc.perform(auth(json(post("/api/v1/sections/" + sectionId + "/lessons/video/upload-url"),
                        Map.of("fileName", "a.mp4", "contentType", "video/mp4", "sizeBytes", 100)), otherInstructor))
                .andExpect(status().isForbidden());
        mockMvc.perform(auth(post("/api/v1/courses/" + courseId + "/publish"), otherInstructor))
                .andExpect(status().isForbidden());
    }

    @Test
    void anonymousCannotAuthor() throws Exception {
        mockMvc.perform(json(post("/api/v1/courses/" + courseId + "/sections"), Map.of("title", "X")))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/v1/courses/" + courseId + "/sections/" + sectionId))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/courses/" + courseId + "/preview")).andExpect(status().isUnauthorized());
    }

    @Test
    void sectionOfAnotherCourseCannotBeDeletedThroughMine() throws Exception {
        UUID otherCourse = createCourse(otherInstructor, createCategory());
        UUID otherSection = createSection(otherInstructor, otherCourse);

        mockMvc.perform(auth(delete("/api/v1/courses/" + courseId + "/sections/" + otherSection), owner))
                .andExpect(status().isNotFound());
        mockMvc.perform(auth(get("/api/v1/courses/" + otherCourse + "/sections"), otherInstructor))
                .andExpect(jsonPath("$[0].sectionId").value(otherSection.toString()));
    }

    @Test
    void ownerDeletesOwnSection() throws Exception {
        mockMvc.perform(auth(delete("/api/v1/courses/" + courseId + "/sections/" + sectionId), owner))
                .andExpect(status().isNoContent());
    }

    @Test
    void previewIsOwnerOnlyAndContentNeedsEnrollment() throws Exception {
        mockMvc.perform(auth(get("/api/v1/courses/" + courseId + "/preview"), owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preview").value(true));
        mockMvc.perform(auth(get("/api/v1/courses/" + courseId + "/preview"), otherInstructor))
                .andExpect(status().isForbidden());
        // Draft: not found for a learner, enrolled or not
        mockMvc.perform(auth(get("/api/v1/courses/" + courseId + "/content"), bearer(UUID.randomUUID(), LEARNER)))
                .andExpect(status().isNotFound());
    }

    @Test
    void playlistOfUnknownLessonIsNotFoundEvenAnonymously() throws Exception {
        mockMvc.perform(get("/api/v1/lessons/" + UUID.randomUUID() + "/hls/master.m3u8"))
                .andExpect(status().isNotFound());
    }
}
