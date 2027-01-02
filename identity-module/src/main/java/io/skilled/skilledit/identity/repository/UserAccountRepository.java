package io.skilled.skilledit.identity.repository;

import io.skilled.skilledit.identity.domain.InstructorStatus;
import io.skilled.skilledit.identity.domain.UserAccount;
import io.skilled.skilledit.identity.domain.AccountStatus;
import io.skilled.skilledit.security.PlatformRole;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserAccountRepository extends JpaRepository<UserAccount, UUID>, JpaSpecificationExecutor<UserAccount> {

    /** {@code email} must already be normalized (see {@link UserAccount#normalizeEmail}). */
    Optional<UserAccount> findByEmail(String email);

    boolean existsByEmail(String email);

    Optional<UserAccount> findByGoogleSub(String googleSub);

    List<UserAccount> findAllByInstructorStatusOrderByCreatedAtAsc(InstructorStatus instructorStatus);

    /** Email or full name contains {@code text}, case ignored. */
    static Specification<UserAccount> matches(String text) {
        String pattern = "%" + text.trim().toLowerCase(java.util.Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("email")), pattern, '\\'),
                cb.like(cb.lower(root.get("fullName")), pattern, '\\'));
    }

    static Specification<UserAccount> hasRole(PlatformRole role) {
        return (root, query, cb) -> cb.isMember(role, root.get("roles"));
    }

    static Specification<UserAccount> hasStatus(AccountStatus status) {
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    static Specification<UserAccount> hasInstructorStatus(InstructorStatus status) {
        return (root, query, cb) -> cb.equal(root.get("instructorStatus"), status);
    }
}
