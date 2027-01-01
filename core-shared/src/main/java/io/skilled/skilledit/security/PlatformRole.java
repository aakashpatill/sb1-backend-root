package io.skilled.skilledit.security;

/**
 * Account-level roles. A user can hold several at once: every user is a {@code LEARNER}, an approved
 * instructor also holds {@code INSTRUCTOR}, and an admin holds all three.
 */
public enum PlatformRole {
    LEARNER,
    INSTRUCTOR,
    ADMIN
}
