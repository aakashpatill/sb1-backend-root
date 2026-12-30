package io.skilled.skilledit.access;

import io.skilled.skilledit.domain.Course;
import io.skilled.skilledit.exception.CourseAccessDeniedException;
import io.skilled.skilledit.exception.CourseNotFoundException;
import io.skilled.skilledit.internal.CourseStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CourseAccessPolicyTest {

    private static final UUID INSTRUCTOR = UUID.randomUUID();
    private static final UUID LEARNER = UUID.randomUUID();

    private final CourseAccessPolicy enrolledPolicy = new CourseAccessPolicy((s, c) -> s.equals(LEARNER));
    private final CourseAccessPolicy nobodyEnrolled = new CourseAccessPolicy((s, c) -> false);

    @ParameterizedTest
    @EnumSource(CourseStatus.class)
    void ownerCanPreviewInAnyStatus(CourseStatus status) {
        assertThatCode(() -> nobodyEnrolled.requireCanView(course(status), CourseViewer.instructor(INSTRUCTOR)))
                .doesNotThrowAnyException();
    }

    @Test
    void otherInstructorIsForbidden() {
        assertThatThrownBy(() -> nobodyEnrolled.requireCanView(course(CourseStatus.PUBLISHED),
                CourseViewer.instructor(UUID.randomUUID())))
                .isInstanceOf(CourseAccessDeniedException.class);
    }

    @ParameterizedTest
    @EnumSource(value = CourseStatus.class, names = {"PUBLISHED", "ARCHIVED"})
    void enrolledLearnerCanViewPublishedOrArchived(CourseStatus status) {
        assertThatCode(() -> enrolledPolicy.requireCanView(course(status), CourseViewer.learner(LEARNER)))
                .doesNotThrowAnyException();
    }

    @Test
    void draftIsNotFoundForLearnersEvenIfEnrolled() {
        assertThatThrownBy(() -> enrolledPolicy.requireCanView(course(CourseStatus.DRAFT), CourseViewer.learner(LEARNER)))
                .isInstanceOf(CourseNotFoundException.class);
    }

    @Test
    void learnerNotEnrolledIsForbidden() {
        assertThatThrownBy(() -> nobodyEnrolled.requireCanView(course(CourseStatus.PUBLISHED), CourseViewer.learner(LEARNER)))
                .isInstanceOf(CourseAccessDeniedException.class);
    }

    @Test
    void requireOwnerRejectsOtherInstructor() {
        assertThatCode(() -> nobodyEnrolled.requireOwner(course(CourseStatus.DRAFT), INSTRUCTOR)).doesNotThrowAnyException();
        assertThatThrownBy(() -> nobodyEnrolled.requireOwner(course(CourseStatus.DRAFT), UUID.randomUUID()))
                .isInstanceOf(CourseAccessDeniedException.class);
    }

    private static Course course(CourseStatus status) {
        return Course.builder().courseId(UUID.randomUUID()).instructorId(INSTRUCTOR).title("C").status(status).build();
    }
}
