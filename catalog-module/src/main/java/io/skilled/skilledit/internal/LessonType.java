package io.skilled.skilledit.internal;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "LessonType", enumAsRef = true, description = """
        Kind of lesson:
        * `VIDEO`: uploaded video, transcoded to HLS
        * `TEXT`: written content
        * `YOUTUBE`: embedded YouTube video
        * `QUIZ`: multiple-choice quiz""")
public enum LessonType {
    VIDEO,
    TEXT,
    YOUTUBE,
    QUIZ
}
