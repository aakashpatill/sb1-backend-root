package io.skilled.skilledit.identity.service;

import io.skilled.skilledit.identity.domain.AccountStatus;
import io.skilled.skilledit.identity.domain.InstructorStatus;
import io.skilled.skilledit.identity.domain.UserAccount;
import io.skilled.skilledit.identity.dto.AdminUserResponse;
import io.skilled.skilledit.identity.dto.PageResponse;
import io.skilled.skilledit.identity.exception.InvalidAccountTransitionException;
import io.skilled.skilledit.identity.exception.UserNotFoundException;
import io.skilled.skilledit.identity.repository.RefreshTokenRepository;
import io.skilled.skilledit.identity.repository.UserAccountRepository;
import io.skilled.skilledit.security.PlatformRole;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import static io.skilled.skilledit.identity.repository.UserAccountRepository.hasInstructorStatus;
import static io.skilled.skilledit.identity.repository.UserAccountRepository.hasRole;
import static io.skilled.skilledit.identity.repository.UserAccountRepository.hasStatus;
import static io.skilled.skilledit.identity.repository.UserAccountRepository.matches;

/**
 * Finding and managing accounts. Suspension ends every refresh session at once; an access token already issued
 * stays valid until it expires (at most {@code skilledit.security.jwt.access-token-ttl}).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminUserService {

    public static final int MAX_PAGE_SIZE = 100;
    public static final int MAX_LOOKUP_IDS = 100;

    private final UserAccountRepository userAccountRepository;
    private final RefreshTokenRepository refreshTokenRepository;

    /** Newest accounts first. */
    @Transactional(readOnly = true)
    public PageResponse<AdminUserResponse> search(@Nullable String q, @Nullable PlatformRole role,
                                                  @Nullable AccountStatus status,
                                                  @Nullable InstructorStatus instructorStatus, int page, int size) {
        Specification<UserAccount> spec = Specification.unrestricted();
        if (q != null && !q.isBlank()) {
            spec = spec.and(matches(q));
        }
        if (role != null) {
            spec = spec.and(hasRole(role));
        }
        if (status != null) {
            spec = spec.and(hasStatus(status));
        }
        if (instructorStatus != null) {
            spec = spec.and(hasInstructorStatus(instructorStatus));
        }
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        return PageResponse.of(userAccountRepository.findAll(spec, pageable), AdminUserResponse::from);
    }

    /** The users with these IDs; unknown IDs are left out. */
    @Transactional(readOnly = true)
    public List<AdminUserResponse> lookup(Collection<UUID> ids) {
        if (ids.size() > MAX_LOOKUP_IDS) {
            throw new IllegalArgumentException("At most " + MAX_LOOKUP_IDS + " ids can be looked up at once");
        }
        return userAccountRepository.findAllById(ids).stream().map(AdminUserResponse::from).toList();
    }

    @Transactional
    public AdminUserResponse suspend(UUID userId, UUID adminId) {
        if (userId.equals(adminId)) {
            throw new InvalidAccountTransitionException("You cannot suspend yourself");
        }
        UserAccount user = find(userId);
        user.suspend();
        int revoked = refreshTokenRepository.revokeAllForUser(userId, Instant.now());
        log.warn("Admin {} suspended user {} and revoked {} refresh token(s)", adminId, userId, revoked);
        return AdminUserResponse.from(user);
    }

    @Transactional
    public AdminUserResponse reactivate(UUID userId, UUID adminId) {
        UserAccount user = find(userId);
        user.reactivate();
        log.info("Admin {} reactivated user {}", adminId, userId);
        return AdminUserResponse.from(user);
    }

    private UserAccount find(UUID userId) {
        return userAccountRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + userId));
    }
}
