package io.skilled.skilledit.controller;

import java.util.UUID;

/**
 * Temporary mocking for the pre-Security phase: callers identify themselves with the {@code X-Instructor-Id}
 * header, and authoring endpoints fall back to a fixed instructor when it is missing. Removed once the
 * controllers take the authenticated user.
 */
final class DevIdentityHeaders {

    static final UUID DEFAULT_INSTRUCTOR_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    private DevIdentityHeaders() {
    }

    static UUID resolveInstructorId(UUID instructorId) {
        return instructorId != null ? instructorId : DEFAULT_INSTRUCTOR_ID;
    }
}
