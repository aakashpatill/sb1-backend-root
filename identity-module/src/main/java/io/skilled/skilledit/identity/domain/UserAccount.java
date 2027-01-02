package io.skilled.skilledit.identity.domain;

import io.skilled.skilledit.identity.exception.InvalidAccountTransitionException;
import io.skilled.skilledit.identity.exception.InvalidInstructorTransitionException;
import io.skilled.skilledit.security.PlatformRole;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/** A person who can sign in, with email/password, Google, or both. */
@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "user_id", updatable = false, nullable = false)
    private UUID userId;

    @Column(name = "email", nullable = false, unique = true, length = 320)
    private String email;

    /** Null for Google-only accounts. */
    @Column(name = "password_hash")
    private String passwordHash;

    @Column(name = "google_sub", unique = true)
    private String googleSub;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(name = "avatar_url", length = 1024)
    private String avatarUrl;

    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private AccountStatus status = AccountStatus.ACTIVE;

    @Enumerated(EnumType.STRING)
    @Column(name = "instructor_status", nullable = false, length = 20)
    private InstructorStatus instructorStatus = InstructorStatus.NONE;

    @Column(name = "instructor_reviewed_by")
    private UUID instructorReviewedBy;

    @Column(name = "instructor_reviewed_at")
    private Instant instructorReviewedAt;

    @Column(name = "instructor_reject_note", length = 500)
    private String instructorRejectNote;

    // Read on every sign-in and refresh to build the access token, so always loaded with the user
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 32)
    @Setter(AccessLevel.NONE)
    private Set<PlatformRole> roles = new HashSet<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /** Emails are compared and stored trimmed and lower-cased. */
    public static String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    /** Email/password sign-up. The email is not verified yet. */
    public static UserAccount local(String email, String passwordHash, String fullName) {
        UserAccount user = base(email, fullName);
        user.passwordHash = passwordHash;
        user.emailVerified = false;
        return user;
    }

    /** First Google sign-in. Google has verified the email. */
    public static UserAccount google(String email, String googleSub, String fullName, String avatarUrl) {
        UserAccount user = base(email, fullName);
        user.googleSub = googleSub;
        user.avatarUrl = avatarUrl;
        user.emailVerified = true;
        return user;
    }

    private static UserAccount base(String email, String fullName) {
        UserAccount user = new UserAccount();
        user.email = normalizeEmail(email);
        user.fullName = fullName;
        user.roles.add(PlatformRole.LEARNER);
        return user;
    }

    public boolean isAdmin() {
        return roles.contains(PlatformRole.ADMIN);
    }

    public boolean isSuspended() {
        return status == AccountStatus.SUSPENDED;
    }

    /** Roles in a stable order (LEARNER, INSTRUCTOR, ADMIN), for tokens and responses. */
    public List<PlatformRole> sortedRoles() {
        return roles.isEmpty() ? List.of() : List.copyOf(EnumSet.copyOf(roles));
    }

    /**
     * Links a Google account that proved it owns this email. If the email was never verified, whoever
     * signed up with a password may not own it (pre-account-takeover), so that password stops working.
     */
    public void linkGoogle(String sub) {
        if (!emailVerified) {
            passwordHash = null;
        }
        googleSub = sub;
        emailVerified = true;
    }

    /** The user asks to become an instructor: NONE or REJECTED -> PENDING. */
    public void requestInstructor() {
        if (instructorStatus != InstructorStatus.NONE && instructorStatus != InstructorStatus.REJECTED) {
            throw new InvalidInstructorTransitionException(
                    "Cannot request instructor access while instructor status is " + instructorStatus);
        }
        instructorStatus = InstructorStatus.PENDING;
        instructorRejectNote = null;
    }

    /** An admin grants the INSTRUCTOR role. */
    public void approveInstructor(UUID reviewerId) {
        if (instructorStatus == InstructorStatus.APPROVED) {
            throw new InvalidInstructorTransitionException("User " + userId + " is already an approved instructor");
        }
        instructorStatus = InstructorStatus.APPROVED;
        roles.add(PlatformRole.INSTRUCTOR);
        recordReview(reviewerId, null);
    }

    /** An admin turns down a request, or takes the INSTRUCTOR role away. Admins cannot be rejected. */
    public void rejectInstructor(UUID reviewerId, String note) {
        if (isAdmin()) {
            throw new InvalidInstructorTransitionException("User " + userId + " is an admin and cannot be rejected as instructor");
        }
        if (instructorStatus != InstructorStatus.PENDING && instructorStatus != InstructorStatus.APPROVED) {
            throw new InvalidInstructorTransitionException(
                    "Cannot reject instructor access while instructor status is " + instructorStatus);
        }
        instructorStatus = InstructorStatus.REJECTED;
        roles.remove(PlatformRole.INSTRUCTOR);
        recordReview(reviewerId, note);
    }

    /** Admins are also approved instructors, so they can author courses. */
    public void grantAdmin() {
        roles.addAll(EnumSet.allOf(PlatformRole.class));
        instructorStatus = InstructorStatus.APPROVED;
        instructorRejectNote = null;
    }

    /** An admin blocks sign-in. Admins cannot be suspended. */
    public void suspend() {
        if (isAdmin()) {
            throw new InvalidAccountTransitionException("User " + userId + " is an admin and cannot be suspended");
        }
        if (status == AccountStatus.SUSPENDED) {
            throw new InvalidAccountTransitionException("User " + userId + " is already suspended");
        }
        status = AccountStatus.SUSPENDED;
    }

    /** An admin lets a suspended user sign in again. */
    public void reactivate() {
        if (status == AccountStatus.ACTIVE) {
            throw new InvalidAccountTransitionException("User " + userId + " is already active");
        }
        status = AccountStatus.ACTIVE;
    }

    private void recordReview(UUID reviewerId, String note) {
        instructorReviewedBy = reviewerId;
        instructorReviewedAt = Instant.now();
        instructorRejectNote = note;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}
