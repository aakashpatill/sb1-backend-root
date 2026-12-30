package io.skilled.skilledit.internal;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "CourseStatus", enumAsRef = true, description = """
        Course lifecycle:
        * `DRAFT`: being authored, not visible to learners
        * `PUBLISHED`: visible to learners
        * `ARCHIVED`: retired; cannot be published or unpublished""")
public enum CourseStatus {
    DRAFT,
    PUBLISHED,
    ARCHIVED
}
