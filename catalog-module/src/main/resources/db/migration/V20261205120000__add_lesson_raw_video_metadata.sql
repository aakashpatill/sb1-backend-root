ALTER TABLE lesson
    ADD COLUMN raw_video_size_bytes BIGINT,
    ADD COLUMN raw_video_content_type VARCHAR(100);
