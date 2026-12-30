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

    private static final UUID TEACHER = UUID.randomUUID();
    private static final UUID STUDENT = UUID.randomUUID();

    private final CourseAccessPolicy enrolledPolicy = new CourseAccessPolicy((s, c) -> s.equals(STUDENT));
    private final CourseAccessPolicy nobodyEnrolled = new CourseAccessPolicy((s, c) -> false);

    @ParameterizedTest
    @EnumSource(CourseStatus.class)
    void ownerCanPreviewInAnyStatus(CourseStatus status) {
        assertThatCode(() -> nobodyEnrolled.requireCanView(course(status), CourseViewer.teacher(TEACHER)))
                .doesNotThrowAnyException();
    }

    @Test
    void otherTeacherIsForbidden() {
        assertThatThrownBy(() -> nobodyEnrolled.requireCanView(course(CourseStatus.PUBLISHED),
                CourseViewer.teacher(UUID.randomUUID())))
                .isInstanceOf(CourseAccessDeniedException.class);
    }

    @ParameterizedTest
    @EnumSource(value = CourseStatus.class, names = {"PUBLISHED", "ARCHIVED"})
    void enrolledStudentCanViewPublishedOrArchived(CourseStatus status) {
        assertThatCode(() -> enrolledPolicy.requireCanView(course(status), CourseViewer.student(STUDENT)))
                .doesNotThrowAnyException();
    }

    @Test
    void draftIsNotFoundForStudentsEvenIfEnrolled() {
        assertThatThrownBy(() -> enrolledPolicy.requireCanView(course(CourseStatus.DRAFT), CourseViewer.student(STUDENT)))
                .isInstanceOf(CourseNotFoundException.class);
    }

    @Test
    void studentNotEnrolledIsForbidden() {
        assertThatThrownBy(() -> nobodyEnrolled.requireCanView(course(CourseStatus.PUBLISHED), CourseViewer.student(STUDENT)))
                .isInstanceOf(CourseAccessDeniedException.class);
    }

    @Test
    void requireOwnerRejectsOtherTeacher() {
        assertThatCode(() -> nobodyEnrolled.requireOwner(course(CourseStatus.DRAFT), TEACHER)).doesNotThrowAnyException();
        assertThatThrownBy(() -> nobodyEnrolled.requireOwner(course(CourseStatus.DRAFT), UUID.randomUUID()))
                .isInstanceOf(CourseAccessDeniedException.class);
    }

    private static Course course(CourseStatus status) {
        return Course.builder().courseId(UUID.randomUUID()).teacherId(TEACHER).title("C").status(status).build();
    }
}
