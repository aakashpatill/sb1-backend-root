package io.skilled.skilledit.internal;

/** Video lesson lifecycle: UPLOADED -> PROCESSING -> READY | FAILED. */
public enum VideoStatus {
    UPLOADED,
    PROCESSING,
    READY,
    FAILED
}
