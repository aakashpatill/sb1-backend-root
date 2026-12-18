-- One uploaded video object can back at most one lesson (NULLs are allowed for non-video lessons).
CREATE UNIQUE INDEX ux_lesson_raw_video_gcs_uri ON lesson (raw_video_gcs_uri);
