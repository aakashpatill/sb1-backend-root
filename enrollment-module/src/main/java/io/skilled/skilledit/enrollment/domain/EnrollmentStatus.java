package io.skilled.skilledit.enrollment.domain;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "EnrollmentStatus", enumAsRef = true, description = """
        * `PENDING`: requested, waiting for review
        * `APPROVED`: the learner can view the course content and play its videos
        * `REJECTED`: turned down; the learner may request again
        * `REVOKED`: access was taken away; the learner may request again""")
public enum EnrollmentStatus {
    PENDING,
    APPROVED,
    REJECTED,
    REVOKED
}
