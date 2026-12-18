# Plan: Lesson video upload (signed URL, max 1 GB) — steps 1–3

     ## Context
     The catalog module already uploads course thumbnails through V4 signed `PUT` URLs (`StorageServiceImpl`).
     We now need lesson **video** upload with the same signed-URL pattern, capped at **1 GB**.
     `Lesson` already has `rawVideoGcsUri`, `hlsManifestUrl` and `videoStatus` (`PENDING/UPLOADED/PROCESSING/READY/FAILED`), so this plan fills the raw-upload part.
     Transcoding (Pub/Sub, Transcoder API) and bucket CORS/lifecycle setup are **out of scope** (steps 4–5).

     Chosen approach: **GCS resumable upload started by a signed `POST` URL** (`x-goog-resumable: start`).
     The 1 GB limit is enforced in three layers: the request DTO (`@Max`), the service check before signing, and a check of the real object size on `/complete`.
     An object that is too large or has the wrong type is deleted and the lesson is marked `FAILED`.

     All paths below are relative to `catalog-module/src/main/`. Base package `io.skilled.skilledit` = `java/io/skilled/skilledit/`.

     ---

     ## Step 1: Storage layer

     ### 1a. `properties/GcpStorageProperties.java` (modify): add to `StorageConfig`
     ```java
     @NotBlank
     private String videoPrefix = "raw-videos/";

     @Min(value = 1, message = "Max video size must be positive")
     private long maxVideoSizeBytes = 1_073_741_824L; // 1 GB

     @Min(value = 1, message = "Video upload url duration must be at least 1 minute")
     private long videoUploadUrlDurationMinutes = 60;
     ```

     ### 1b. `resources/application.yml` (modify): under `gcp.storage`
     ```yaml
         video-prefix: raw-videos/
         max-video-size-bytes: 1073741824
         video-upload-url-duration-minutes: 60
     ```

     ### 1c. Signing stays separate per media type (no shared helper)
     `StorageServiceImpl` is **not modified**: the thumbnail `PUT` and `GET` keep their inline `storage.signUrl(...)` calls.
     `VideoStorageServiceImpl` gets its own private signing method (see 1e). The video URL needs different options (`POST`, `x-goog-resumable: start`, its own duration), so
     it has its own code.

     ### 1d. NEW `service/serviceinterface/VideoStorageService.java`
     ```java
     public interface VideoStorageService {
         VideoUploadUrlResponse generateVideoUploadUrl(UUID courseId, UUID lessonId,
                                                       String originalFilename, String contentType, long sizeBytes);
         Blob getUploadedVideo(String objectPath);   // null if missing
         void deleteVideo(String objectPath);
         long getMaxVideoSizeBytes();
         String normalizeVideoContentType(String contentType); // validates + lowercases
     }
     ```

     ### 1e. NEW `service/serviceimplementation/VideoStorageServiceImpl.java`
     - `ALLOWED_VIDEO_TYPES = Map.of("video/mp4", ".mp4", "video/webm", ".webm", "video/quicktime", ".mov")`
     - `normalizeVideoContentType`: trim and lowercase. Throws `UnsupportedVideoTypeException` if the type is not allowed.
     - `generateVideoUploadUrl`:
       1. Normalize the type. If `sizeBytes <= 0` or `> maxVideoSizeBytes`, throw `VideoTooLargeException` (a value `<= 0` throws `IllegalArgumentException`).
       2. The extension comes from the filename if it matches `\.(mp4|webm|mov)`, otherwise from the type map. Same idea as `extractSafeExtension`.
       3. `objectPath = videoPrefix + courseId + "/" + lessonId + "/" + UUID.randomUUID() + ext`
       4. `extHeaders = Map.of("Content-Type", ct, "x-goog-resumable", "start")`
       5. `signResumableUploadUrl(objectPath, ct, extHeaders)`: a private method in this class:
          ```java
          private URL signResumableUploadUrl(String objectPath, String contentType, Map<String, String> extHeaders) {
              BlobInfo blobInfo = BlobInfo.newBuilder(bucketName(), objectPath)
                      .setContentType(contentType)
                      .build();
              return storage.signUrl(
                      blobInfo,
                      gcpStorageProperties.getStorage().getVideoUploadUrlDurationMinutes(),
                      TimeUnit.MINUTES,
                      Storage.SignUrlOption.httpMethod(HttpMethod.POST),
                      Storage.SignUrlOption.withExtHeaders(extHeaders),
                      Storage.SignUrlOption.withV4Signature());
          }
          ```
       6. Return a `VideoUploadUrlResponse` with `uploadMethod="RESUMABLE"`, `httpMethod="POST"`, `requiredHeaders=extHeaders`, `maxSizeBytes`, `expiresInMinutes`.
     - `getUploadedVideo`: checks that the path starts with `videoPrefix` (`IllegalArgumentException` if not), then `storage.get(BlobId.of(bucket, path))`.
     - `deleteVideo`: `storage.delete(BlobId.of(bucket, path))`, logs the result and never throws.

     ## Step 2: Lesson video API and persistence

     ### 2a. NEW migration `resources/db/migration/V20261205120000__add_lesson_raw_video_metadata.sql`
     ```sql
     ALTER TABLE lesson
         ADD COLUMN raw_video_size_bytes BIGINT,
         ADD COLUMN raw_video_content_type VARCHAR(100);
     ```

     ### 2b. `domain/Lesson.java` (modify)
     - Add `@Column(name="raw_video_size_bytes") Long rawVideoSizeBytes;` and `@Column(name="raw_video_content_type", length=100) String rawVideoContentType;`
     - **Fix:** remove `updatable = false` from `updatedAt`. Without this, status changes never update `updated_at`.

     ### 2c. DTOs (NEW)
     `dto/request/VideoUploadUrlRequestDto.java`
     ```java
     public record VideoUploadUrlRequestDto(
         @NotBlank(message = "fileName is required") String fileName,
         @NotBlank(message = "contentType is required") String contentType,
         @NotNull @Positive
         @Max(value = 1_073_741_824L, message = "Video cannot exceed 1 GB") Long sizeBytes
     ) {}
     ```
     `dto/response/VideoUploadUrlResponse.java` (`@Data @Builder`): `signedUrl, objectPath, uploadMethod, httpMethod, Map<String,String> requiredHeaders, String
     requiredContentType, long maxSizeBytes, long expiresInMinutes`.

     `dto/response/LessonVideoStatusResponse.java` (record): `UUID lessonId, VideoStatus videoStatus, String objectPath, Long sizeBytes, String contentType`.

     ### 2d. `repository/LessonRepository.java` (modify)
     Add a fetch that loads the course id without lazy-loading problems:
     ```java
     @Query("select l from Lesson l join fetch l.section s join fetch s.course where l.lessonId = :lessonId")
     Optional<Lesson> findWithCourseByLessonId(@Param("lessonId") UUID lessonId);
     ```

     ### 2e. NEW `service/serviceinterface/LessonVideoService.java` and `service/serviceimplementation/LessonVideoServiceImpl.java`
     Uses `LessonRepository` and `VideoStorageService` (through the **interface**).
     - `requestUploadUrl(UUID lessonId, VideoUploadUrlRequestDto dto)` with `@Transactional`:
       1. Load the lesson or throw `LessonNotFoundException`. If `lessonType != VIDEO`, throw `InvalidLessonStateException`.
       2. If status is `PROCESSING` or `READY`, throw `InvalidLessonStateException("Video already uploaded")`.
       3. If a previous `rawVideoGcsUri` exists (re-upload), call `deleteVideo(old)`.
       4. `resp = videoStorageService.generateVideoUploadUrl(courseId, lessonId, ...)`
       5. Set `rawVideoGcsUri = resp.objectPath`, `rawVideoContentType`, `rawVideoSizeBytes = dto.sizeBytes` (expected), `videoStatus = PENDING`. Return `resp`.
     - `completeUpload(UUID lessonId)` with `@Transactional(noRollbackFor = VideoValidationException.class)`:
       1. Load the lesson. If status is not `PENDING` or `rawVideoGcsUri == null`, throw `InvalidLessonStateException`.
       2. `blob = getUploadedVideo(path)`. If it is null or `size == 0`, throw `VideoNotUploadedException`. The status stays `PENDING` so the client can retry.
       3. If `blob.getSize() > max` or `!ct.equalsIgnoreCase(blob.getContentType())`, call `deleteVideo`, set status `FAILED`, save, then throw `VideoTooLargeException` or
     `UnsupportedVideoTypeException`.
       4. Otherwise set `rawVideoSizeBytes = blob.getSize()`, `videoStatus = UPLOADED`, and return `LessonVideoStatusResponse`.

     ### 2f. NEW `controller/LessonVideoController.java`
     ```java
     @RestController
     @RequestMapping("/api/v1/lessons/{lessonId}/video")
     @RequiredArgsConstructor
     public class LessonVideoController {
         private final LessonVideoService lessonVideoService;

         @PostMapping("/upload-url")
         public ResponseEntity<VideoUploadUrlResponse> createUploadUrl(
                 @PathVariable UUID lessonId, @Valid @RequestBody VideoUploadUrlRequestDto dto) {
             return ResponseEntity.ok(lessonVideoService.requestUploadUrl(lessonId, dto));
         }

         @PostMapping("/complete")
         public ResponseEntity<LessonVideoStatusResponse> complete(@PathVariable UUID lessonId) {
             return ResponseEntity.ok(lessonVideoService.completeUpload(lessonId));
         }
     }
     ```

     ## Step 3: Exceptions and handler

     NEW in `exception/`:
     - `LessonNotFoundException extends ResourceNotFoundException` → 404 (already handled)
     - `VideoValidationException extends RuntimeException`: the base class used for `noRollbackFor`
       - `VideoTooLargeException extends VideoValidationException` → **413**
       - `UnsupportedVideoTypeException extends VideoValidationException` → **415**
     - `InvalidLessonStateException extends ResourceConflictException` → 409 (already handled)
     - `VideoNotUploadedException extends RuntimeException` → **400**

     `CatalogExceptionHandler.java` (modify): add handlers that follow the existing `ProblemDetail` style (title, instance, timestamp):
     - `VideoTooLargeException` → `HttpStatus.PAYLOAD_TOO_LARGE`, `maxSizeBytes` property
     - `UnsupportedVideoTypeException` → `HttpStatus.UNSUPPORTED_MEDIA_TYPE`
     - `VideoNotUploadedException`, `IllegalArgumentException` → `HttpStatus.BAD_REQUEST`. This also turns the thumbnail's bad-type error from a 500 into a 400.
     - Small fix: the 404 handler title says `"Category Not Found"`. Change it to `"Resource Not Found"`.

     Small related fix: in `CourseServiceImpl`, inject `StorageService` (the interface) instead of `StorageServiceImpl`.

     ---

     ## Client contract (for frontend)
     1. `POST /api/v1/lessons/{id}/video/upload-url` with `{fileName, contentType, sizeBytes}`.
     2. `POST signedUrl` with an empty body and the exact `requiredHeaders`. Read the session URI from the `Location` response header.
     3. `PUT` to the session URI in chunks (multiples of 256 KiB, e.g. 8 MiB) using `Content-Range: bytes a-b/total`. A `308` means continue; `200/201` means done.
        To resume, send `PUT` with `Content-Range: bytes */total`.
     4. `POST /api/v1/lessons/{id}/video/complete`.

     Note: browser uploads need bucket CORS allowing `POST, PUT`, header `x-goog-resumable` and exposing `Location` (step 4).

     ## Verification
     1. `./mvnw -pl catalog-module -am compile`, then start `app-runner`. Flyway should apply the new migration.
     2. Insert or choose a `VIDEO` lesson in the DB, then:
        ```bash
        curl -s -X POST localhost:8080/api/v1/lessons/$LID/video/upload-url -H 'Content-Type: application/json' \
          -d '{"fileName":"a.mp4","contentType":"video/mp4","sizeBytes":5242880}'
        SESSION=$(curl -si -X POST "$SIGNED" -H 'Content-Type: video/mp4' -H 'x-goog-resumable: start' -d '' | grep -i '^location' | cut -d' ' -f2 | tr -d '\r')
        curl -X PUT "$SESSION" -H 'Content-Type: video/mp4' --upload-file a.mp4
        curl -s -X POST localhost:8080/api/v1/lessons/$LID/video/complete   # expect videoStatus=UPLOADED
        ```
     3. Negative cases:
        - `sizeBytes` = 2 GB → 400 (`@Max`)
        - `contentType=image/png` → 415
        - `/complete` before upload → 400
        - TEXT lesson → 409
        - Upload a file with a different content type than declared → 415, status `FAILED`, blob deleted
     4. Thumbnail regression: `GET /api/v1/courses/upload-url` still works and course creation with a thumbnail still passes. `StorageServiceImpl` is unchanged, so the risk
     is low.
     5. Unit tests (optional): mock `Storage` in `VideoStorageServiceImpl` for the size and type checks. Mock the repo and storage in `LessonVideoServiceImpl` for the state
     transitions.

⏺ That's the full updated plan, and the separate-signing change is in sections 1c and 1e.

Two small things in it are worth fixing before I implement:

1. Section 1e, item 1, is muddled: it says sizeBytes <= 0 throws VideoTooLargeException, then says it throws IllegalArgumentException. It should read: <= 0 →
   IllegalArgumentException (400), and > maxVideoSizeBytes → VideoTooLargeException (413).
2. bucketName() doesn't exist yet: the new signing method calls it. VideoStorageServiceImpl needs a one-line private method returning
   gcpStorageProperties.getStorage().getBucketName(), or the call can just be written out inline.

The &lt; and &gt; you see in the output are only how the terminal shows < and >. The file itself has the normal characters.