package io.skilled.skilledit.internal;

import io.swagger.v3.oas.annotations.media.Schema;

/** Video lesson lifecycle: UPLOADED -> PROCESSING -> READY | FAILED. */
@Schema(name = "VideoStatus", enumAsRef = true, description = """
        Video lesson lifecycle, `UPLOADED` → `PROCESSING` → `READY` or `FAILED`:
        * `UPLOADED`: raw video stored, transcoding not started
        * `PROCESSING`: being transcoded
        * `READY`: playable
        * `FAILED`: transcoding failed; see `transcodeErrorMessage`""")
public enum VideoStatus {
    UPLOADED,
    PROCESSING,
    READY,
    FAILED
}
