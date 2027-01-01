package io.skilled.skilledit.config;

import io.skilled.skilledit.openapi.schema.ProblemResponse;
import io.skilled.skilledit.openapi.schema.PublishProblemResponse;
import io.skilled.skilledit.openapi.schema.ValidationProblemResponse;
import io.skilled.skilledit.openapi.schema.VideoTooLargeProblemResponse;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.examples.Example;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springdoc.core.properties.SpringDocConfigProperties;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.info.BuildProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static io.skilled.skilledit.openapi.OpenApiComponents.*;

/**
 * Global part of the OpenAPI document: info, servers, tags and the reusable components the {@code *Api}
 * interfaces reference. Per-endpoint docs live on those interfaces; schema docs live on the DTOs.
 */
@Configuration(proxyBeanMethods = false)
public class OpenApiConfig {

    private static final String DESCRIPTION = """
            Backend API for creating and publishing courses on Skilledit.

            **Course authoring flow**
            1. Pick or create a category (`Categories`).
            2. Optionally upload a thumbnail, then create the course (`Courses`). It starts as `DRAFT`.
            3. Add sections (`Sections`) and video lessons to them (`Video Lessons`). Videos go straight to
               storage through signed URLs, then are transcoded in the background.
            4. Publish the course once every section has lessons and every video is `READY`.

            **Errors** are returned as [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) Problem Details
            (`application/problem+json`).

            **Authentication**
            1. Sign up (`register`) or sign in (`login`, `signInWithGoogle`). The body has a short-lived
               `accessToken`; an HttpOnly `skilledit_rt` refresh cookie is set for `/api/v1/auth`.
            2. Send `Authorization: Bearer <accessToken>` on every call that needs it (the lock icon).
            3. When it expires (`401`), call `refreshSession` (with credentials, no body) for a new one. Also
               refresh after the user's roles change, e.g. once an admin approves them as instructor.

            Every user is a `LEARNER`. Authoring needs the `INSTRUCTOR` role, granted by an admin
            (`instructorStatus` `PENDING` -> `APPROVED`); categories and approvals need `ADMIN`.""";

    @Bean
    OpenAPI skilleditOpenApi(ObjectProvider<BuildProperties> buildProperties,
                             SpringDocConfigProperties springDocProperties,
                             @Value("${app.openapi.server-url:http://localhost:${server.port:8080}}") String serverUrl) {
        String version = buildProperties.stream().map(BuildProperties::getVersion).findFirst().orElse("dev");

        Components components = new Components()
                .responses(errorResponses())
                .addSecuritySchemes(BEARER_AUTH, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("Access token from `register`, `login`, `signInWithGoogle` or `refreshSession`."));
        problemSchemas(springDocProperties.isOpenapi31()).forEach(components::addSchemas);

        return new OpenAPI()
                .info(new Info()
                        .title("Skilledit API")
                        .version(version)
                        .description(DESCRIPTION))
                .servers(List.of(new Server().url(serverUrl).description("Local development")))
                .tags(List.of(
                        new Tag().name(TAG_AUTH).description("Sign-up, sign-in (password or Google), token refresh and sign-out."),
                        new Tag().name(TAG_USERS).description("The signed-in user's own account."),
                        new Tag().name(TAG_ADMIN).description("Administration: instructor approval and admin grants."),
                        new Tag().name(TAG_CATEGORIES).description("Course categories, in an admin-defined display order."),
                        new Tag().name(TAG_COURSES).description("Courses: create, read, publish and unpublish, thumbnail upload, and the learner view (instructor preview and enrolled learners)."),
                        new Tag().name(TAG_SECTIONS).description("The sections that make up a course's curriculum."),
                        new Tag().name(TAG_VIDEO_LESSONS).description("Video lessons: direct-to-storage upload, then background transcoding."),
                        new Tag().name(TAG_PLAYBACK).description("HLS playback of video lessons, with the same access rules as the course content."),
                        new Tag().name(TAG_ENROLLMENTS).description("Joining a course: learner requests, reviewed by an admin (or the course's instructor, when allowed).")))
                .components(components);
    }

    /** Every operation can fail unexpectedly; adding 500 here keeps the *Api interfaces short. */
    @Bean
    OperationCustomizer internalServerErrorResponse() {
        return (operation, handlerMethod) -> {
            operation.getResponses().addApiResponse("500", new ApiResponse().$ref(REF_INTERNAL_SERVER_ERROR));
            return operation;
        };
    }

    /** Every operation that needs a bearer token can answer 401 when it is missing or expired. */
    @Bean
    OperationCustomizer unauthorizedResponse() {
        return (operation, handlerMethod) -> {
            if (operation.getSecurity() != null && !operation.getSecurity().isEmpty()
                    && !operation.getResponses().containsKey("401")) {
                operation.getResponses().addApiResponse("401", new ApiResponse().$ref(REF_UNAUTHORIZED));
            }
            return operation;
        };
    }

    private static Map<String, Schema> problemSchemas(boolean openapi31) {
        ModelConverters converters = ModelConverters.getInstance(openapi31);
        Map<String, Schema> schemas = new LinkedHashMap<>();
        for (Class<?> type : List.of(ProblemResponse.class, ValidationProblemResponse.class,
                PublishProblemResponse.class, VideoTooLargeProblemResponse.class)) {
            schemas.putAll(converters.readAll(type));
        }
        return schemas;
    }

    private static Map<String, ApiResponse> errorResponses() {
        Map<String, ApiResponse> responses = new LinkedHashMap<>();
        responses.put(BAD_REQUEST, problem(
                "The request is malformed, e.g. a path or query parameter is missing or has the wrong format.",
                "Problem", Map.of(
                        "type", "about:blank", "title", "Bad Request", "status", 400,
                        "detail", "Unsupported file type: image/gif. Allowed types: JPEG, PNG, WEBP",
                        "instance", "/api/v1/courses/upload-url", "timestamp", "2026-12-29T10:15:30Z")));
        responses.put(VALIDATION_FAILED, problem(
                "The request is invalid. When body fields fail validation, `errors` lists each one.",
                "ValidationProblem", Map.of(
                        "type", "about:blank", "title", "Invalid Request Content", "status", 400,
                        "detail", "Validation failed for one or more fields",
                        "instance", "/api/v1/category", "timestamp", "2026-12-29T10:15:30Z",
                        "errors", List.of(Map.of("field", "categoryName", "message", "Category name is required")))));
        responses.put(UNAUTHORIZED, problem(
                "No valid access token: it is missing, malformed or expired. Call `refreshSession` and retry, "
                        + "or sign in again. Sign-in endpoints also use this for wrong credentials.",
                "Problem", Map.of(
                        "type", "about:blank", "title", "Unauthorized", "status", 401,
                        "detail", "The access token is invalid or has expired",
                        "instance", "/api/v1/courses", "timestamp", "2026-12-29T10:15:30Z")));
        responses.put(FORBIDDEN, problem(
                "The caller is signed in but not allowed to do this: a role is missing (e.g. `INSTRUCTOR`), "
                        + "or they do not own the resource.",
                "Problem", Map.of(
                        "type", "about:blank", "title", "Forbidden", "status", 403,
                        "detail", "You are not allowed to modify course 3fa85f64-5717-4562-b3fc-2c963f66afa6",
                        "instance", "/api/v1/courses/3fa85f64-5717-4562-b3fc-2c963f66afa6/publish",
                        "timestamp", "2026-12-29T10:15:30Z")));
        responses.put(NOT_FOUND, problem(
                "A resource in the path or body does not exist.",
                "Problem", Map.of(
                        "type", "about:blank", "title", "Resource Not Found", "status", 404,
                        "detail", "Category not found with ID: 3fa85f64-5717-4562-b3fc-2c963f66afa6",
                        "instance", "/api/v1/category/3fa85f64-5717-4562-b3fc-2c963f66afa6",
                        "timestamp", "2026-12-29T10:15:30Z")));
        responses.put(CONFLICT, problem(
                "The request conflicts with the current state, e.g. a duplicate name or a disallowed status change.",
                "Problem", Map.of(
                        "type", "about:blank", "title", "Resource Conflict", "status", 409,
                        "detail", "Category already exists with name: Web Development",
                        "instance", "/api/v1/category", "timestamp", "2026-12-29T10:15:30Z")));
        responses.put(PUBLISH_VALIDATION_FAILED, problem(
                "The course cannot be published: it is `ARCHIVED`, or its content breaks the publish rules "
                        + "(then `violations` lists every reason).",
                "PublishProblem", Map.of(
                        "type", "about:blank", "title", "Course Not Ready To Publish", "status", 409,
                        "detail", "Course is not ready to publish",
                        "instance", "/api/v1/courses/3fa85f64-5717-4562-b3fc-2c963f66afa6/publish",
                        "timestamp", "2026-12-29T10:15:30Z",
                        "violations", List.of(Map.of(
                                "code", "EMPTY_SECTION",
                                "sectionId", "9b2d7f1e-3c4a-4e5b-8f6a-1d2c3b4a5e6f",
                                "message", "Section 'Getting Started' has no lessons")))));
        responses.put(PAYLOAD_TOO_LARGE, problem(
                "The video is larger than the allowed maximum.",
                "VideoTooLargeProblem", Map.of(
                        "type", "about:blank", "title", "Video Too Large", "status", 413,
                        "detail", "Video size 2147483648 bytes exceeds the maximum of 1073741824 bytes",
                        "instance", "/api/v1/sections/9b2d7f1e-3c4a-4e5b-8f6a-1d2c3b4a5e6f/lessons/video/upload-url",
                        "timestamp", "2026-12-29T10:15:30Z", "maxSizeBytes", 1073741824L)));
        responses.put(UNSUPPORTED_MEDIA_TYPE, problem(
                "The video type is not supported. Allowed types: MP4, WEBM, MOV.",
                "Problem", Map.of(
                        "type", "about:blank", "title", "Unsupported Media Type", "status", 415,
                        "detail", "Unsupported video type: video/avi. Allowed types: MP4, WEBM, MOV",
                        "instance", "/api/v1/sections/9b2d7f1e-3c4a-4e5b-8f6a-1d2c3b4a5e6f/lessons/video/upload-url",
                        "timestamp", "2026-12-29T10:15:30Z")));
        // Unhandled exceptions reach Boot's /error endpoint, whose body is not Problem Details; no schema is promised.
        responses.put(INTERNAL_SERVER_ERROR, new ApiResponse().description("Unexpected server error."));
        return responses;
    }

    private static ApiResponse problem(String description, String schemaName, Map<String, Object> example) {
        MediaType mediaType = new MediaType()
                .schema(new Schema<>().$ref("#/components/schemas/" + schemaName))
                .examples(Map.of("example", new Example().value(example)));
        return new ApiResponse().description(description).content(new Content().addMediaType(PROBLEM_JSON, mediaType));
    }
}
