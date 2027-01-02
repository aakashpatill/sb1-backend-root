package io.skilled.skilledit.identity.service;

import io.skilled.skilledit.identity.domain.InstructorStatus;
import io.skilled.skilledit.identity.domain.UserAccount;
import io.skilled.skilledit.identity.dto.InstructorApplicantResponse;
import io.skilled.skilledit.identity.dto.UserResponse;
import io.skilled.skilledit.identity.exception.UserNotFoundException;
import io.skilled.skilledit.identity.repository.UserAccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Who may author courses. Users ask (at sign-up or later), admins approve or reject. Role changes reach the
 * user's access token at their next refresh.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InstructorApprovalService {

    private final UserAccountRepository userAccountRepository;

    @Transactional(readOnly = true)
    public List<InstructorApplicantResponse> list(InstructorStatus status) {
        return userAccountRepository.findAllByInstructorStatusOrderByCreatedAtAsc(status).stream()
                .map(InstructorApplicantResponse::from)
                .toList();
    }

    @Transactional
    public UserResponse approve(UUID userId, UUID reviewerId) {
        UserAccount user = find(userId);
        user.approveInstructor(reviewerId);
        log.info("Admin {} approved instructor {}", reviewerId, userId);
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse reject(UUID userId, UUID reviewerId, String reason) {
        UserAccount user = find(userId);
        user.rejectInstructor(reviewerId, reason == null || reason.isBlank() ? null : reason.trim());
        log.info("Admin {} rejected instructor {}", reviewerId, userId);
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse requestInstructor(UUID userId) {
        UserAccount user = find(userId);
        user.requestInstructor();
        log.info("User {} asked to become an instructor", userId);
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse makeAdmin(UUID userId, UUID grantedBy) {
        UserAccount user = find(userId);
        user.grantAdmin();
        log.warn("Admin {} granted ADMIN to user {}", grantedBy, userId);
        return UserResponse.from(user);
    }

    private UserAccount find(UUID userId) {
        return userAccountRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + userId));
    }
}
