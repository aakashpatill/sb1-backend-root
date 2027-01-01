package io.skilled.skilledit.enrollment.service;

import io.skilled.skilledit.domain.Course;
import io.skilled.skilledit.enrollment.access.EnrollmentApprovalPolicy;
import io.skilled.skilledit.enrollment.config.EnrollmentProperties;
import io.skilled.skilledit.enrollment.domain.Enrollment;
import io.skilled.skilledit.enrollment.domain.EnrollmentStatus;
import io.skilled.skilledit.enrollment.dto.EnrollmentResponse;
import io.skilled.skilledit.enrollment.exception.EnrollmentConflictException;
import io.skilled.skilledit.enrollment.exception.EnrollmentNotFoundException;
import io.skilled.skilledit.enrollment.repository.EnrollmentRepository;
import io.skilled.skilledit.exception.CourseNotFoundException;
import io.skilled.skilledit.internal.CourseStatus;
import io.skilled.skilledit.repository.CourseRepository;
import io.skilled.skilledit.security.AuthenticatedUser;
import io.skilled.skilledit.security.PlatformRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static io.skilled.skilledit.security.PlatformRole.ADMIN;
import static io.skilled.skilledit.security.PlatformRole.INSTRUCTOR;
import static io.skilled.skilledit.security.PlatformRole.LEARNER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EnrollmentServiceTest {

    @Mock
    private EnrollmentRepository enrollmentRepository;
    @Mock
    private CourseRepository courseRepository;

    private EnrollmentService service;
    private final UUID instructorId = UUID.randomUUID();
    private final UUID courseId = UUID.randomUUID();
    private final AuthenticatedUser learner = user(UUID.randomUUID(), LEARNER);
    private final AuthenticatedUser admin = user(UUID.randomUUID(), LEARNER, INSTRUCTOR, ADMIN);

    @BeforeEach
    void setUp() {
        service = new EnrollmentService(enrollmentRepository, courseRepository,
                new EnrollmentApprovalPolicy(new EnrollmentProperties()));
    }

    private static AuthenticatedUser user(UUID id, PlatformRole... roles) {
        return new AuthenticatedUser(id, id + "@test", Set.of(roles));
    }

    private void course(CourseStatus status) {
        when(courseRepository.findById(courseId)).thenReturn(Optional.of(
                Course.builder().courseId(courseId).instructorId(instructorId).status(status).build()));
    }

    private void saveReturnsArgument() {
        when(enrollmentRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void requestCreatesPendingEnrollment() {
        course(CourseStatus.PUBLISHED);
        when(enrollmentRepository.findByLearnerIdAndCourseId(learner.userId(), courseId)).thenReturn(Optional.empty());
        saveReturnsArgument();

        EnrollmentResponse response = service.request(courseId, learner);

        assertThat(response.status()).isEqualTo(EnrollmentStatus.PENDING);
        assertThat(response.learnerId()).isEqualTo(learner.userId());
        assertThat(response.requestedAt()).isNotNull();
    }

    @Test
    void draftAndArchivedCoursesCannotBeJoined() {
        course(CourseStatus.DRAFT);
        assertThatThrownBy(() -> service.request(courseId, learner)).isInstanceOf(CourseNotFoundException.class);

        course(CourseStatus.ARCHIVED);
        assertThatThrownBy(() -> service.request(courseId, learner)).isInstanceOf(CourseNotFoundException.class);
    }

    @Test
    void instructorCannotEnrollInOwnCourseButCanInOthers() {
        course(CourseStatus.PUBLISHED);
        assertThatThrownBy(() -> service.request(courseId, user(instructorId, LEARNER, INSTRUCTOR)))
                .isInstanceOf(EnrollmentConflictException.class);

        AuthenticatedUser otherInstructor = user(UUID.randomUUID(), LEARNER, INSTRUCTOR);
        when(enrollmentRepository.findByLearnerIdAndCourseId(otherInstructor.userId(), courseId)).thenReturn(Optional.empty());
        saveReturnsArgument();
        assertThat(service.request(courseId, otherInstructor).status()).isEqualTo(EnrollmentStatus.PENDING);
    }

    @Test
    void pendingOrApprovedRequestIsAConflict() {
        course(CourseStatus.PUBLISHED);
        Enrollment pending = Enrollment.request(learner.userId(), courseId);
        when(enrollmentRepository.findByLearnerIdAndCourseId(learner.userId(), courseId)).thenReturn(Optional.of(pending));
        assertThatThrownBy(() -> service.request(courseId, learner)).isInstanceOf(EnrollmentConflictException.class);

        pending.approve(admin.userId());
        assertThatThrownBy(() -> service.request(courseId, learner))
                .isInstanceOf(EnrollmentConflictException.class)
                .hasMessageContaining("already enrolled");
    }

    @Test
    void rejectedLearnerMayAskAgain() {
        course(CourseStatus.PUBLISHED);
        Enrollment rejected = Enrollment.request(learner.userId(), courseId);
        rejected.reject(admin.userId(), "Full");
        when(enrollmentRepository.findByLearnerIdAndCourseId(learner.userId(), courseId)).thenReturn(Optional.of(rejected));
        saveReturnsArgument();

        EnrollmentResponse response = service.request(courseId, learner);

        assertThat(response.status()).isEqualTo(EnrollmentStatus.PENDING);
        assertThat(response.reviewedBy()).isNull();
        assertThat(response.rejectionReason()).isNull();
    }

    @Test
    void parallelFirstRequestsBecomeAConflict() {
        course(CourseStatus.PUBLISHED);
        when(enrollmentRepository.findByLearnerIdAndCourseId(learner.userId(), courseId)).thenReturn(Optional.empty());
        when(enrollmentRepository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("uq"));

        assertThatThrownBy(() -> service.request(courseId, learner)).isInstanceOf(EnrollmentConflictException.class);
    }

    @Test
    void adminApprovesAndRejectsPendingOnly() {
        course(CourseStatus.PUBLISHED);
        Enrollment enrollment = Enrollment.request(learner.userId(), courseId);
        UUID enrollmentId = UUID.randomUUID();
        when(enrollmentRepository.findById(enrollmentId)).thenReturn(Optional.of(enrollment));

        EnrollmentResponse approved = service.approve(enrollmentId, admin);
        assertThat(approved.status()).isEqualTo(EnrollmentStatus.APPROVED);
        assertThat(approved.reviewedBy()).isEqualTo(admin.userId());
        assertThat(approved.reviewedAt()).isNotNull();

        assertThatThrownBy(() -> service.reject(enrollmentId, admin, "late"))
                .isInstanceOf(EnrollmentConflictException.class);
    }

    @Test
    void rejectStoresTrimmedReasonOrNone() {
        course(CourseStatus.PUBLISHED);
        UUID enrollmentId = UUID.randomUUID();
        when(enrollmentRepository.findById(enrollmentId)).thenReturn(Optional.of(Enrollment.request(learner.userId(), courseId)));

        assertThat(service.reject(enrollmentId, admin, "  Course is full ").rejectionReason()).isEqualTo("Course is full");

        when(enrollmentRepository.findById(enrollmentId)).thenReturn(Optional.of(Enrollment.request(learner.userId(), courseId)));
        assertThat(service.reject(enrollmentId, admin, "  ").rejectionReason()).isNull();
    }

    @Test
    void reviewerWithoutRightsSeesNotFound() {
        course(CourseStatus.PUBLISHED);
        UUID enrollmentId = UUID.randomUUID();
        when(enrollmentRepository.findById(enrollmentId)).thenReturn(Optional.of(Enrollment.request(learner.userId(), courseId)));

        // Flag is off: even the owner cannot review
        assertThatThrownBy(() -> service.approve(enrollmentId, user(instructorId, LEARNER, INSTRUCTOR)))
                .isInstanceOf(EnrollmentNotFoundException.class);
    }

    @Test
    void unknownEnrollmentIsNotFound() {
        UUID enrollmentId = UUID.randomUUID();
        when(enrollmentRepository.findById(enrollmentId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.approve(enrollmentId, admin)).isInstanceOf(EnrollmentNotFoundException.class);
    }
}
