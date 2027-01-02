package io.skilled.skilledit.access;

import io.skilled.skilledit.domain.Course;
import io.skilled.skilledit.domain.Lesson;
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

    // requireCanStream

    @ParameterizedTest
    @EnumSource(CourseStatus.class)
    void ownerCanStreamInAnyStatus(CourseStatus status) {
        assertThatCode(() -> nobodyEnrolled.requireCanStream(course(status), lesson(false), INSTRUCTOR))
                .doesNotThrowAnyException();
    }

    @Test
    void draftIsNotFoundForNonOwnersEvenForPreviewOrEnrolled() {
        assertThatThrownBy(() -> enrolledPolicy.requireCanStream(course(CourseStatus.DRAFT), lesson(true), LEARNER))
                .isInstanceOf(CourseNotFoundException.class);
        assertThatThrownBy(() -> enrolledPolicy.requireCanStream(course(CourseStatus.DRAFT), lesson(true), null))
                .isInstanceOf(CourseNotFoundException.class);
    }

    @Test
    void anyoneCanStreamPreviewLessonOfPublishedCourse() {
        assertThatCode(() -> nobodyEnrolled.requireCanStream(course(CourseStatus.PUBLISHED), lesson(true), null))
                .doesNotThrowAnyException();
        assertThatCode(() -> nobodyEnrolled.requireCanStream(course(CourseStatus.PUBLISHED), lesson(true), UUID.randomUUID()))
                .doesNotThrowAnyException();
    }

    @Test
    void previewLessonOfArchivedCourseNeedsEnrollment() {
        assertThatThrownBy(() -> nobodyEnrolled.requireCanStream(course(CourseStatus.ARCHIVED), lesson(true), null))
                .isInstanceOf(CourseAccessDeniedException.class);
        assertThatCode(() -> enrolledPolicy.requireCanStream(course(CourseStatus.ARCHIVED), lesson(true), LEARNER))
                .doesNotThrowAnyException();
    }

    @ParameterizedTest
    @EnumSource(value = CourseStatus.class, names = {"PUBLISHED", "ARCHIVED"})
    void enrolledUserCanStream(CourseStatus status) {
        assertThatCode(() -> enrolledPolicy.requireCanStream(course(status), lesson(false), LEARNER))
                .doesNotThrowAnyException();
    }

    @Test
    void instructorEnrolledInAnotherInstructorsCourseCanStream() {
        // LEARNER here stands for an approved instructor who owns other courses: the account role does not matter.
        Course someoneElses = course(CourseStatus.PUBLISHED);
        assertThatCode(() -> enrolledPolicy.requireCanStream(someoneElses, lesson(false), LEARNER))
                .doesNotThrowAnyException();
    }

    @Test
    void notEnrolledOrAnonymousIsForbidden() {
        assertThatThrownBy(() -> nobodyEnrolled.requireCanStream(course(CourseStatus.PUBLISHED), lesson(false), LEARNER))
                .isInstanceOf(CourseAccessDeniedException.class);
        assertThatThrownBy(() -> enrolledPolicy.requireCanStream(course(CourseStatus.PUBLISHED), lesson(false), null))
                .isInstanceOf(CourseAccessDeniedException.class);
    }

    // requirePubliclyVisible

    @Test
    void publishedCourseIsPubliclyVisible() {
        assertThatCode(() -> nobodyEnrolled.requirePubliclyVisible(course(CourseStatus.PUBLISHED), null))
                .doesNotThrowAnyException();
    }

    @ParameterizedTest
    @EnumSource(value = CourseStatus.class, names = {"DRAFT", "ARCHIVED"})
    void unpublishedCourseIsHiddenExceptFromOwner(CourseStatus status) {
        assertThatThrownBy(() -> nobodyEnrolled.requirePubliclyVisible(course(status), null))
                .isInstanceOf(CourseNotFoundException.class);
        assertThatThrownBy(() -> nobodyEnrolled.requirePubliclyVisible(course(status), UUID.randomUUID()))
                .isInstanceOf(CourseNotFoundException.class);
        assertThatCode(() -> nobodyEnrolled.requirePubliclyVisible(course(status), INSTRUCTOR))
                .doesNotThrowAnyException();
    }

    private static Lesson lesson(boolean preview) {
        return Lesson.builder().lessonId(UUID.randomUUID()).title("L").isPreview(preview).build();
    }

    private static Course course(CourseStatus status) {
        return Course.builder().courseId(UUID.randomUUID()).instructorId(INSTRUCTOR).title("C").status(status).build();
    }
}
