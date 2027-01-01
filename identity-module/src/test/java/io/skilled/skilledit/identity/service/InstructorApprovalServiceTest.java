package io.skilled.skilledit.identity.service;

import io.skilled.skilledit.identity.config.IdentityProperties;
import io.skilled.skilledit.identity.domain.InstructorStatus;
import io.skilled.skilledit.identity.domain.UserAccount;
import io.skilled.skilledit.identity.dto.UserResponse;
import io.skilled.skilledit.identity.exception.InvalidInstructorTransitionException;
import io.skilled.skilledit.identity.exception.UserNotFoundException;
import io.skilled.skilledit.identity.repository.UserAccountRepository;
import io.skilled.skilledit.security.PlatformRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InstructorApprovalServiceTest {

    private static final UUID ADMIN = UUID.randomUUID();

    @Mock UserAccountRepository users;

    @Test
    void approvePendingGrantsInstructorRole() {
        UserAccount user = pending();
        InstructorApprovalService service = new InstructorApprovalService(users);

        UserResponse response = service.approve(user.getUserId(), ADMIN);

        assertThat(response.instructorStatus()).isEqualTo(InstructorStatus.APPROVED);
        assertThat(response.roles()).containsExactly(PlatformRole.LEARNER, PlatformRole.INSTRUCTOR);
        assertThat(user.getInstructorReviewedBy()).isEqualTo(ADMIN);
    }

    @Test
    void rejectStoresTrimmedReason() {
        UserAccount user = pending();

        new InstructorApprovalService(users).reject(user.getUserId(), ADMIN, "  Add a bio  ");

        assertThat(user.getInstructorStatus()).isEqualTo(InstructorStatus.REJECTED);
        assertThat(user.getInstructorRejectNote()).isEqualTo("Add a bio");
    }

    @Test
    void adminCannotBeRejected() {
        UserAccount user = pending();
        user.grantAdmin();

        assertThatThrownBy(() -> new InstructorApprovalService(users).reject(user.getUserId(), ADMIN, null))
                .isInstanceOf(InvalidInstructorTransitionException.class);
        assertThat(user.isAdmin()).isTrue();
    }

    @Test
    void requestTwiceIsConflict() {
        UserAccount user = pending();

        assertThatThrownBy(() -> new InstructorApprovalService(users).requestInstructor(user.getUserId()))
                .isInstanceOf(InvalidInstructorTransitionException.class);
    }

    @Test
    void makeAdminGrantsAllRoles() {
        UserAccount user = pending();

        UserResponse response = new InstructorApprovalService(users).makeAdmin(user.getUserId(), ADMIN);

        assertThat(response.roles()).containsExactly(PlatformRole.LEARNER, PlatformRole.INSTRUCTOR, PlatformRole.ADMIN);
        assertThat(response.instructorStatus()).isEqualTo(InstructorStatus.APPROVED);
    }

    @Test
    void unknownUserIsNotFound() {
        UUID id = UUID.randomUUID();
        when(users.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> new InstructorApprovalService(users).approve(id, ADMIN))
                .isInstanceOf(UserNotFoundException.class);
    }

    @Test
    void listsByStatus() {
        UserAccount user = UserAccount.local("a@b.io", "h", "A");
        when(users.findAllByInstructorStatusOrderByCreatedAtAsc(InstructorStatus.PENDING)).thenReturn(List.of(user));

        assertThat(new InstructorApprovalService(users).list(InstructorStatus.PENDING))
                .singleElement().satisfies(a -> assertThat(a.email()).isEqualTo("a@b.io"));
    }

    @Test
    void bootstrapRunPromotesExistingUser() {
        IdentityProperties properties = new IdentityProperties();
        properties.getBootstrap().setAdminEmail("boss@example.com");
        UserAccount boss = UserAccount.local("boss@example.com", "h", "Boss");
        when(users.findByEmail("boss@example.com")).thenReturn(Optional.of(boss));

        new AdminBootstrap(users, properties).run(null);

        assertThat(boss.isAdmin()).isTrue();
    }

    @Test
    void blankBootstrapEmailDoesNothing() {
        new AdminBootstrap(users, new IdentityProperties()).run(null);

        verify(users, never()).findByEmail(org.mockito.ArgumentMatchers.any());
    }

    private UserAccount pending() {
        UserAccount user = UserAccount.local("a@b.io", "h", "A");
        user.setUserId(UUID.randomUUID());
        user.requestInstructor();
        when(users.findById(user.getUserId())).thenReturn(Optional.of(user));
        return user;
    }
}
