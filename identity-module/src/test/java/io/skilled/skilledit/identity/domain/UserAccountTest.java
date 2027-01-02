package io.skilled.skilledit.identity.domain;

import io.skilled.skilledit.identity.exception.InvalidAccountTransitionException;
import io.skilled.skilledit.identity.exception.InvalidInstructorTransitionException;
import io.skilled.skilledit.security.PlatformRole;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserAccountTest {

    private static final UUID ADMIN = UUID.randomUUID();

    @Test
    void newAccountIsLearnerWithNormalizedEmail() {
        UserAccount user = UserAccount.local("  Ada@Example.COM ", "hash", "Ada");

        assertThat(user.getEmail()).isEqualTo("ada@example.com");
        assertThat(user.sortedRoles()).containsExactly(PlatformRole.LEARNER);
        assertThat(user.getInstructorStatus()).isEqualTo(InstructorStatus.NONE);
        assertThat(user.isEmailVerified()).isFalse();
    }

    @Test
    void requestThenApproveGrantsInstructor() {
        UserAccount user = UserAccount.local("a@b.io", "hash", "A");

        user.requestInstructor();
        assertThat(user.getInstructorStatus()).isEqualTo(InstructorStatus.PENDING);
        assertThat(user.getRoles()).doesNotContain(PlatformRole.INSTRUCTOR);

        user.approveInstructor(ADMIN);
        assertThat(user.getInstructorStatus()).isEqualTo(InstructorStatus.APPROVED);
        assertThat(user.sortedRoles()).containsExactly(PlatformRole.LEARNER, PlatformRole.INSTRUCTOR);
        assertThat(user.getInstructorReviewedBy()).isEqualTo(ADMIN);
        assertThat(user.getInstructorReviewedAt()).isNotNull();
    }

    @Test
    void rejectRemovesInstructorAndAllowsAskingAgain() {
        UserAccount user = UserAccount.local("a@b.io", "hash", "A");
        user.requestInstructor();
        user.approveInstructor(ADMIN);

        user.rejectInstructor(ADMIN, "No bio");
        assertThat(user.getInstructorStatus()).isEqualTo(InstructorStatus.REJECTED);
        assertThat(user.getRoles()).doesNotContain(PlatformRole.INSTRUCTOR);
        assertThat(user.getInstructorRejectNote()).isEqualTo("No bio");

        user.requestInstructor();
        assertThat(user.getInstructorStatus()).isEqualTo(InstructorStatus.PENDING);
        assertThat(user.getInstructorRejectNote()).isNull();
    }

    @Test
    void invalidTransitionsAreRejected() {
        UserAccount user = UserAccount.local("a@b.io", "hash", "A");
        assertThatThrownBy(() -> user.rejectInstructor(ADMIN, null)).isInstanceOf(InvalidInstructorTransitionException.class);

        user.requestInstructor();
        assertThatThrownBy(user::requestInstructor).isInstanceOf(InvalidInstructorTransitionException.class);

        user.approveInstructor(ADMIN);
        assertThatThrownBy(() -> user.approveInstructor(ADMIN)).isInstanceOf(InvalidInstructorTransitionException.class);
    }

    @Test
    void adminHoldsAllRolesAndCannotBeRejected() {
        UserAccount user = UserAccount.local("a@b.io", "hash", "A");

        user.grantAdmin();

        assertThat(user.sortedRoles()).containsExactly(PlatformRole.LEARNER, PlatformRole.INSTRUCTOR, PlatformRole.ADMIN);
        assertThat(user.getInstructorStatus()).isEqualTo(InstructorStatus.APPROVED);
        assertThatThrownBy(() -> user.rejectInstructor(ADMIN, null)).isInstanceOf(InvalidInstructorTransitionException.class);
    }

    @Test
    void linkingGoogleToUnverifiedAccountDropsThePassword() {
        UserAccount squatted = UserAccount.local("a@b.io", "hash", "A");

        squatted.linkGoogle("google-sub");

        assertThat(squatted.getPasswordHash()).isNull();
        assertThat(squatted.getGoogleSub()).isEqualTo("google-sub");
        assertThat(squatted.isEmailVerified()).isTrue();
    }

    @Test
    void linkingGoogleToVerifiedAccountKeepsThePassword() {
        UserAccount user = UserAccount.local("a@b.io", "hash", "A");
        user.setEmailVerified(true);

        user.linkGoogle("google-sub");

        assertThat(user.getPasswordHash()).isEqualTo("hash");
        assertThat(user.getGoogleSub()).isEqualTo("google-sub");
    }

    @Test
    void suspendAndReactivate() {
        UserAccount user = UserAccount.local("a@b.io", "hash", "A");

        user.suspend();
        assertThat(user.isSuspended()).isTrue();
        assertThatThrownBy(user::suspend).isInstanceOf(InvalidAccountTransitionException.class);

        user.reactivate();
        assertThat(user.getStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThatThrownBy(user::reactivate).isInstanceOf(InvalidAccountTransitionException.class);
    }

    @Test
    void adminsCannotBeSuspended() {
        UserAccount user = UserAccount.local("a@b.io", "hash", "A");
        user.grantAdmin();

        assertThatThrownBy(user::suspend).isInstanceOf(InvalidAccountTransitionException.class);
        assertThat(user.isSuspended()).isFalse();
    }
}
