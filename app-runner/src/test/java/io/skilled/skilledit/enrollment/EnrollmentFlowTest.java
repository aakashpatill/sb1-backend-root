package io.skilled.skilledit.enrollment;

import io.skilled.skilledit.IntegrationTestSupport;
import io.skilled.skilledit.internal.CourseStatus;
import io.skilled.skilledit.repository.CourseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;
import java.util.UUID;

import static io.skilled.skilledit.security.PlatformRole.ADMIN;
import static io.skilled.skilledit.security.PlatformRole.INSTRUCTOR;
import static io.skilled.skilledit.security.PlatformRole.LEARNER;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Enrollment requests and admin review, end to end through the content endpoint. */
class EnrollmentFlowTest extends IntegrationTestSupport {

    @Autowired
    private CourseRepository courseRepository;

    private UUID instructorId;
    private String instructor;
    private String admin;
    private UUID learnerId;
    private String learner;
    private UUID courseId;

    @BeforeEach
    void setUp() throws Exception {
        instructorId = UUID.randomUUID();
        instructor = bearer(instructorId, INSTRUCTOR);
        admin = bearer(UUID.randomUUID(), ADMIN);
        learnerId = UUID.randomUUID();
        learner = bearer(learnerId, LEARNER);
        courseId = createCourse(instructor, createCategory());
        createSection(instructor, courseId);
        // Publishing needs a ready lesson; these tests only need the status
        courseRepository.findById(courseId).ifPresent(course -> {
            course.setStatus(CourseStatus.PUBLISHED);
            courseRepository.save(course);
        });
    }

    private UUID requestEnrollment(String bearer) throws Exception {
        MvcResult result = mockMvc.perform(auth(post("/api/v1/courses/" + courseId + "/enrollments"), bearer))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();
        return UUID.fromString(body(result).path("enrollmentId").asString());
    }

    @Test
    void approvedEnrollmentOpensTheContent() throws Exception {
        mockMvc.perform(auth(get("/api/v1/courses/" + courseId + "/content"), learner))
                .andExpect(status().isForbidden());

        UUID enrollmentId = requestEnrollment(learner);
        // Pending is not enough
        mockMvc.perform(auth(get("/api/v1/courses/" + courseId + "/content"), learner))
                .andExpect(status().isForbidden());

        mockMvc.perform(auth(get("/api/v1/enrollments").param("status", "PENDING").param("courseId", courseId.toString()), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].enrollmentId", hasItem(enrollmentId.toString())))
                .andExpect(jsonPath("$[*].status", everyItem(is("PENDING"))));
        mockMvc.perform(auth(post("/api/v1/enrollments/" + enrollmentId + "/approve"), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(auth(get("/api/v1/courses/" + courseId + "/content"), learner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preview").value(false));
        mockMvc.perform(auth(get("/api/v1/enrollments/me"), learner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("APPROVED"));
        // Reviewing twice is a conflict
        mockMvc.perform(auth(post("/api/v1/enrollments/" + enrollmentId + "/approve"), admin))
                .andExpect(status().isConflict());
    }

    @Test
    void instructorEnrolledInSomeoneElsesCourseGetsTheLearnerView() throws Exception {
        String otherInstructor = bearer(UUID.randomUUID(), INSTRUCTOR);
        UUID enrollmentId = requestEnrollment(otherInstructor);
        mockMvc.perform(auth(post("/api/v1/enrollments/" + enrollmentId + "/approve"), admin))
                .andExpect(status().isOk());

        mockMvc.perform(auth(get("/api/v1/courses/" + courseId + "/content"), otherInstructor))
                .andExpect(status().isOk());
        // Enrollment does not make them an author
        mockMvc.perform(auth(get("/api/v1/courses/" + courseId + "/preview"), otherInstructor))
                .andExpect(status().isForbidden());
    }

    @Test
    void duplicatesAndOwnCourseAreConflicts() throws Exception {
        requestEnrollment(learner);
        mockMvc.perform(auth(post("/api/v1/courses/" + courseId + "/enrollments"), learner))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Resource Conflict"));
        mockMvc.perform(auth(post("/api/v1/courses/" + courseId + "/enrollments"), instructor))
                .andExpect(status().isConflict());
    }

    @Test
    void draftOrUnknownCourseIsNotFound() throws Exception {
        UUID draft = createCourse(instructor, createCategory());
        mockMvc.perform(auth(post("/api/v1/courses/" + draft + "/enrollments"), learner))
                .andExpect(status().isNotFound());
        mockMvc.perform(auth(post("/api/v1/courses/" + UUID.randomUUID() + "/enrollments"), learner))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Resource Not Found"));
    }

    @Test
    void rejectedLearnerCanAskAgain() throws Exception {
        UUID enrollmentId = requestEnrollment(learner);
        mockMvc.perform(auth(json(post("/api/v1/enrollments/" + enrollmentId + "/reject"),
                        Map.of("reason", "Prerequisites missing")), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.rejectionReason").value("Prerequisites missing"));

        UUID again = requestEnrollment(learner);
        org.assertj.core.api.Assertions.assertThat(again).isEqualTo(enrollmentId);
    }

    @Test
    void onlyAdminsReviewWhileTheFlagIsOff() throws Exception {
        UUID enrollmentId = requestEnrollment(learner);

        // The course's own instructor: listing is 403, approving looks like an unknown enrollment
        mockMvc.perform(auth(get("/api/v1/enrollments"), instructor))
                .andExpect(status().isForbidden());
        mockMvc.perform(auth(post("/api/v1/enrollments/" + enrollmentId + "/approve"), instructor))
                .andExpect(status().isNotFound());
        // A learner is stopped by the URL rules
        mockMvc.perform(auth(get("/api/v1/enrollments"), learner))
                .andExpect(status().isForbidden());
        mockMvc.perform(auth(post("/api/v1/enrollments/" + enrollmentId + "/approve"), learner))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/courses/" + courseId + "/enrollments"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void myEnrollmentsShowOnlyMine() throws Exception {
        requestEnrollment(learner);
        mockMvc.perform(auth(get("/api/v1/enrollments/me"), bearer(UUID.randomUUID(), LEARNER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].learnerId", not(hasItem(learnerId.toString()))));
    }

    @Test
    void adminRevokesAccessAndTheLearnerMayAskAgain() throws Exception {
        UUID enrollmentId = requestEnrollment(learner);
        // Only APPROVED can be revoked
        mockMvc.perform(auth(post("/api/v1/enrollments/" + enrollmentId + "/revoke"), admin))
                .andExpect(status().isConflict());
        mockMvc.perform(auth(post("/api/v1/enrollments/" + enrollmentId + "/approve"), admin))
                .andExpect(status().isOk());
        // Instructors and learners are stopped by the URL rules
        mockMvc.perform(auth(post("/api/v1/enrollments/" + enrollmentId + "/revoke"), instructor))
                .andExpect(status().isForbidden());
        mockMvc.perform(auth(post("/api/v1/enrollments/" + enrollmentId + "/revoke"), learner))
                .andExpect(status().isForbidden());

        mockMvc.perform(auth(json(post("/api/v1/enrollments/" + enrollmentId + "/revoke"),
                        Map.of("reason", "Abuse")), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REVOKED"))
                .andExpect(jsonPath("$.rejectionReason").value("Abuse"));
        mockMvc.perform(auth(get("/api/v1/courses/" + courseId + "/content"), learner))
                .andExpect(status().isForbidden());

        UUID again = requestEnrollment(learner);
        org.assertj.core.api.Assertions.assertThat(again).isEqualTo(enrollmentId);
    }

    @Test
    void listingCarriesCourseTitlesAndFiltersByLearner() throws Exception {
        UUID enrollmentId = requestEnrollment(learner);
        requestEnrollment(bearer(UUID.randomUUID(), LEARNER));
        String title = courseRepository.findById(courseId).orElseThrow().getTitle();

        mockMvc.perform(auth(get("/api/v1/enrollments").param("learnerId", learnerId.toString()), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].enrollmentId").value(enrollmentId.toString()))
                .andExpect(jsonPath("$[0].courseTitle").value(title));
        mockMvc.perform(auth(get("/api/v1/enrollments/me"), learner))
                .andExpect(jsonPath("$[0].courseTitle").value(title));
    }

    @Test
    void adminTakesACourseDown() throws Exception {
        UUID enrollmentId = requestEnrollment(learner);
        mockMvc.perform(auth(post("/api/v1/enrollments/" + enrollmentId + "/approve"), admin))
                .andExpect(status().isOk());

        mockMvc.perform(auth(get("/api/v1/admin/courses").param("status", "PUBLISHED").param("size", "100"), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].courseId", hasItem(courseId.toString())));
        mockMvc.perform(auth(post("/api/v1/admin/courses/" + courseId + "/unpublish"), instructor))
                .andExpect(status().isForbidden());

        mockMvc.perform(auth(post("/api/v1/admin/courses/" + courseId + "/unpublish"), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT"));
        mockMvc.perform(get("/api/v1/courses/" + courseId))
                .andExpect(status().isNotFound());
        mockMvc.perform(auth(get("/api/v1/courses/" + courseId + "/content"), learner))
                .andExpect(status().isNotFound());
        mockMvc.perform(auth(post("/api/v1/admin/courses/" + UUID.randomUUID() + "/unpublish"), admin))
                .andExpect(status().isNotFound());
    }
}
