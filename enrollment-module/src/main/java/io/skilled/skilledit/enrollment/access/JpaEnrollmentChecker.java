package io.skilled.skilledit.enrollment.access;

import io.skilled.skilledit.access.EnrollmentChecker;
import io.skilled.skilledit.enrollment.domain.EnrollmentStatus;
import io.skilled.skilledit.enrollment.repository.EnrollmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** The real {@link EnrollmentChecker}: only an APPROVED enrollment gives access. Replaces catalog's placeholder. */
@Component
@RequiredArgsConstructor
public class JpaEnrollmentChecker implements EnrollmentChecker {

    private final EnrollmentRepository enrollmentRepository;

    @Override
    @Transactional(readOnly = true)
    public boolean isEnrolled(UUID learnerId, UUID courseId) {
        return enrollmentRepository.existsByLearnerIdAndCourseIdAndStatus(learnerId, courseId, EnrollmentStatus.APPROVED);
    }
}
