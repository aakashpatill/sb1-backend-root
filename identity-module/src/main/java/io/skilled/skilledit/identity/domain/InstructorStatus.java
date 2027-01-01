package io.skilled.skilledit.identity.domain;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "InstructorStatus", enumAsRef = true, description = """
        Where the user is in becoming an instructor:
        * `NONE`: never asked
        * `PENDING`: asked (at sign-up or later), waiting for an admin; the user does not have the `INSTRUCTOR` role yet
        * `APPROVED`: holds the `INSTRUCTOR` role
        * `REJECTED`: an admin said no; the user may ask again""")
public enum InstructorStatus {
    NONE,
    PENDING,
    APPROVED,
    REJECTED
}
