package io.skilled.skilledit.enrollment.access;

import io.skilled.skilledit.domain.Course;
import io.skilled.skilledit.enrollment.access.EnrollmentApprovalPolicy.ReviewScope;
import io.skilled.skilledit.enrollment.config.EnrollmentProperties;
import io.skilled.skilledit.enrollment.exception.EnrollmentAccessDeniedException;
import io.skilled.skilledit.exception.CourseAccessDeniedException;
import io.skilled.skilledit.security.AuthenticatedUser;
import io.skilled.skilledit.security.PlatformRole;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static io.skilled.skilledit.security.PlatformRole.ADMIN;
import static io.skilled.skilledit.security.PlatformRole.INSTRUCTOR;
import static io.skilled.skilledit.security.PlatformRole.LEARNER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EnrollmentApprovalPolicyTest {

    private final UUID instructorId = UUID.randomUUID();
    private final Course course = Course.builder().courseId(UUID.randomUUID()).instructorId(instructorId).build();

    private static EnrollmentApprovalPolicy policy(boolean allowInstructorApproval) {
        EnrollmentProperties properties = new EnrollmentProperties();
        properties.setAllowInstructorApproval(allowInstructorApproval);
        return new EnrollmentApprovalPolicy(properties);
    }

    private static AuthenticatedUser user(UUID id, PlatformRole... roles) {
        return new AuthenticatedUser(id, id + "@test", Set.of(roles));
    }

    @Test
    void adminReviewsEverythingWhateverTheFlag() {
        AuthenticatedUser admin = user(UUID.randomUUID(), LEARNER, INSTRUCTOR, ADMIN);
        for (boolean flag : new boolean[]{false, true}) {
            assertThatCode(() -> policy(flag).requireCanReview(admin, course)).doesNotThrowAnyException();
            assertThat(policy(flag).scopeForListing(admin)).isInstanceOf(ReviewScope.AllCourses.class);
        }
    }

    @Test
    void owningInstructorReviewsOnlyWithTheFlag() {
        AuthenticatedUser owner = user(instructorId, LEARNER, INSTRUCTOR);

        assertThatThrownBy(() -> policy(false).requireCanReview(owner, course))
                .isInstanceOf(CourseAccessDeniedException.class);
        assertThatThrownBy(() -> policy(false).scopeForListing(owner))
                .isInstanceOf(EnrollmentAccessDeniedException.class);

        assertThatCode(() -> policy(true).requireCanReview(owner, course)).doesNotThrowAnyException();
        assertThat(policy(true).scopeForListing(owner)).isEqualTo(new ReviewScope.CoursesOf(instructorId));
    }

    @Test
    void instructorOfAnotherCourseNeverReviewsThisOne() {
        AuthenticatedUser other = user(UUID.randomUUID(), LEARNER, INSTRUCTOR);

        assertThatThrownBy(() -> policy(true).requireCanReview(other, course))
                .isInstanceOf(CourseAccessDeniedException.class);
    }

    @Test
    void learnerNeverReviews() {
        AuthenticatedUser learner = user(UUID.randomUUID(), LEARNER);

        assertThatThrownBy(() -> policy(true).requireCanReview(learner, course))
                .isInstanceOf(CourseAccessDeniedException.class);
        assertThatThrownBy(() -> policy(true).scopeForListing(learner))
                .isInstanceOf(EnrollmentAccessDeniedException.class);
    }
}
