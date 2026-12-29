-- Result of the HLS transcoding worker (video_status: UPLOADED -> PROCESSING -> READY | FAILED).
-- hls_manifest_url already exists and holds the master.m3u8 object key inside the HLS bucket.
ALTER TABLE lesson
    ADD COLUMN duration_seconds INT,
    ADD COLUMN transcode_error_message VARCHAR(2000);
