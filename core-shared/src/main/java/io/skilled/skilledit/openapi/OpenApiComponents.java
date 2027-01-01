package io.skilled.skilledit.openapi;

/**
 * Names of the reusable OpenAPI components ({@code #/components/...}) registered in the app's OpenApiConfig.
 * The {@code *Api} interfaces reference them, so one change here keeps the spec and the docs in step.
 */
public final class OpenApiComponents {

    private OpenApiComponents() {
    }

    public static final String PROBLEM_JSON = "application/problem+json";

    // Tags
    public static final String TAG_CATEGORIES = "Categories";
    public static final String TAG_COURSES = "Courses";
    public static final String TAG_SECTIONS = "Sections";
    public static final String TAG_VIDEO_LESSONS = "Video Lessons";
    public static final String TAG_PLAYBACK = "Playback";
    public static final String TAG_AUTH = "Auth";
    public static final String TAG_USERS = "Users";
    public static final String TAG_ADMIN = "Admin";
    public static final String TAG_ENROLLMENTS = "Enrollments";

    // Security scheme: `Authorization: Bearer <accessToken>`, for @SecurityRequirement(name = BEARER_AUTH)
    public static final String BEARER_AUTH = "bearerAuth";

    // X-Instructor-Id header. Declared inline on each operation: OpenAPI forbids the in/name/schema siblings
    // springdoc would add next to a $ref to a parameter component.
    public static final String INSTRUCTOR_ID_HEADER = "X-Instructor-Id";
    public static final String INSTRUCTOR_ID_EXAMPLE = "00000000-0000-0000-0000-000000000001";
    public static final String INSTRUCTOR_ID_DESCRIPTION = "ID of the instructor making the call. Temporary stand-in until "
            + "authentication is added: when it is omitted, the default instructor `" + INSTRUCTOR_ID_EXAMPLE + "` is used.";
    public static final String VIEWER_INSTRUCTOR_ID_DESCRIPTION = "ID of the caller, if they are an instructor. Temporary "
            + "stand-in until authentication is added: the owning instructor also sees courses that are not published.";

    // X-Learner-Id header, the learner counterpart of X-Instructor-Id. Required where it is used.
    public static final String LEARNER_ID_HEADER = "X-Learner-Id";
    public static final String LEARNER_ID_EXAMPLE = "00000000-0000-0000-0000-000000000002";
    public static final String LEARNER_ID_DESCRIPTION = "ID of the learner making the call. Temporary stand-in until "
            + "authentication is added.";

    // Responses
    public static final String BAD_REQUEST = "BadRequest";
    public static final String UNAUTHORIZED = "Unauthorized";
    public static final String VALIDATION_FAILED = "ValidationFailed";
    public static final String FORBIDDEN = "Forbidden";
    public static final String NOT_FOUND = "NotFound";
    public static final String CONFLICT = "Conflict";
    public static final String PUBLISH_VALIDATION_FAILED = "PublishValidationFailed";
    public static final String PAYLOAD_TOO_LARGE = "PayloadTooLarge";
    public static final String UNSUPPORTED_MEDIA_TYPE = "UnsupportedMediaType";
    public static final String INTERNAL_SERVER_ERROR = "InternalServerError";

    // Full references, for @ApiResponse(ref = ...)
    private static final String RESPONSES = "#/components/responses/";
    public static final String REF_BAD_REQUEST = RESPONSES + BAD_REQUEST;
    public static final String REF_UNAUTHORIZED = RESPONSES + UNAUTHORIZED;
    public static final String REF_VALIDATION_FAILED = RESPONSES + VALIDATION_FAILED;
    public static final String REF_FORBIDDEN = RESPONSES + FORBIDDEN;
    public static final String REF_NOT_FOUND = RESPONSES + NOT_FOUND;
    public static final String REF_CONFLICT = RESPONSES + CONFLICT;
    public static final String REF_PUBLISH_VALIDATION_FAILED = RESPONSES + PUBLISH_VALIDATION_FAILED;
    public static final String REF_PAYLOAD_TOO_LARGE = RESPONSES + PAYLOAD_TOO_LARGE;
    public static final String REF_UNSUPPORTED_MEDIA_TYPE = RESPONSES + UNSUPPORTED_MEDIA_TYPE;
    public static final String REF_INTERNAL_SERVER_ERROR = RESPONSES + INTERNAL_SERVER_ERROR;
}
