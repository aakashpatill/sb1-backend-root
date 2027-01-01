# sb1-backend-root

The backend of **SkilledIt**, an online-course platform.

- **Instructors** organise courses into categories, build each course from sections and lessons (video, text,
  YouTube or quiz), upload lesson videos and publish the course.
- **Learners** read the course content and stream lesson videos as HLS.

Tech: Java 21, Spring Boot 4.1 (Web MVC, Data JPA, Flyway, Validation, Actuator), PostgreSQL 16, Google Cloud
Storage, Google Pub/Sub, MapStruct, Lombok, springdoc-openapi. Uploaded videos are transcoded by a separate program,
[`skilledit-worker`](#video-pipeline-end-to-end).

---

## Architecture

### Maven modules

The root `pom.xml` is a parent POM with six modules:

| Module | Status | What it holds |
|---|---|---|
| `app-runner` | Active | The Spring Boot entry point (`SkilleditApplication`), server config (`application.yaml`, port **8081**), OpenAPI setup, integration tests. Depends on `catalog-module` and `identity-module`. |
| `catalog-module` | Active | Nearly all of the current logic: categories, courses, sections, lessons, thumbnail and video upload, transcoding integration, HLS playback, access rules, DB migrations. |
| `identity-module` | Placeholder | Only a `pom.xml` (JWT and Google API client dependencies), meant for authentication. |
| `enrollment-module` | Placeholder | Only a `pom.xml`, meant for enrollments. Until it exists, nobody is enrolled (see `EnrollmentChecker` below). |
| `tracker-module` | Placeholder | Only a `pom.xml`, meant for learner progress. |
| `core-shared` | Placeholder | Only a `pom.xml`, meant for shared code. |

There is no login yet: endpoints identify the caller with the `X-Instructor-Id` or `X-Learner-Id` header.

### Runtime pieces

```mermaid
flowchart LR
    FE[Frontend / browser] -- REST /api/v1 --> BE[Backend :8081<br/>app-runner + catalog-module]
    BE -- JPA / Flyway --> PG[(PostgreSQL<br/>skilled_db)]
    BE -- signed URLs --> GCS1[(GCS thumbnails bucket)]
    FE -- direct upload via signed URL --> GCS2[(GCS raw-videos bucket)]
    BE -- docker run --> W[skilledit-worker]
    W -- download --> GCS2
    W -- upload HLS --> GCS3[(GCS hls-videos bucket)]
    W -- READY / FAILED --> PS[[Pub/Sub topic<br/>video-transcode-events-dev]]
    PS -- subscription --> BE
    FE -- playlists via backend proxy --> BE
    FE -- segments via signed URLs --> GCS3
```

---

## Video pipeline end to end

Video bytes never go through the backend. The browser uploads straight to GCS, and a separate worker does the
transcoding.

**The worker is a separate project, [`sb1-transcode-worker`](https://github.com/saiprasad-kulkarni/sb1-transcode-worker)** (private; see its README).
It's a runtime dependency, not a Maven one: the backend starts its Docker image, `skilledit-worker:local`, and
reads the result from Pub/Sub. **Build that image before you upload videos locally.**

```mermaid
sequenceDiagram
    participant FE as Browser
    participant BE as Backend
    participant Raw as GCS raw-videos
    participant W as skilledit-worker
    participant PS as Pub/Sub
    FE->>BE: POST /api/v1/sections/{sectionId}/lessons/video/upload-url
    BE-->>FE: signed resumable-upload URL (max 1 GB, mp4/webm/mov)
    FE->>Raw: upload the file
    FE->>BE: POST /api/v1/sections/{sectionId}/lessons/video (objectPath, title)
    BE->>BE: check size and type, save lesson as PROCESSING
    BE->>W: after commit: docker run skilledit-worker:local
    W->>PS: READY (manifest key, duration) or FAILED (reason)
    PS->>BE: TranscodeStatusSubscriber
    BE->>BE: LessonTranscodeStatusService updates the lesson
    FE->>BE: GET course content, returns hlsPlaybackUrl for READY lessons
```

The classes involved, all in `catalog-module/.../`:

| Step | Class |
|---|---|
| Signed upload URL, object checks | `service/.../VideoStorageServiceImpl` |
| Create the lesson and publish `VideoLessonCreatedEvent` | `service/.../LessonVideoServiceImpl` |
| Start the worker only after the DB commit | `transcode/TranscodeJobListener` |
| `docker run` the worker | `transcode/LocalDockerJobLauncher` (behind the `TranscodeJobLauncher` interface) |
| Receive events (ack or nack, with a DLQ `video-transcode-events-dlq-dev`) | `transcode/TranscodeStatusSubscriber` |
| Apply the result. Idempotent: `READY` is final, so duplicate or late events change nothing | `transcode/LessonTranscodeStatusService` |

Video status lifecycle (`VideoStatus`): `UPLOADED → PROCESSING → READY` or `FAILED`. A new video lesson starts in
`PROCESSING`. If the worker can't even be started, the lesson is marked `FAILED` right away. On failure, the reason is
saved in `transcodeErrorMessage`.

---

## Running locally

These are the exact steps used on the main development machine. Every cloud resource (GCP project `skilledit-dev`,
buckets, Pub/Sub topic and subscription) already exists. You only need the shared service-account key.

### What you need

| Thing | Notes |
|---|---|
| Java 21 | Any JDK 21 |
| Docker Desktop | Must be **running**: it hosts Postgres and runs the transcoding worker |
| IntelliJ IDEA | The app is run from IntelliJ (a command-line option is below) |
| `course-storage-key.json` | The GCP service-account key. **Ask the project owner for it privately.** Never commit it or post it in chat. |
| The [`sb1-transcode-worker`](https://github.com/saiprasad-kulkarni/sb1-transcode-worker) repo | The video transcoding worker (private: ask the owner for access) |

### Folder layout

Keep the key **next to** this repository, not inside it:

```
my_projects/
├── course-storage-key.json     ← the shared key
└── sb1-backend-root/           ← this repository
```

`sb1-transcode-worker` can be cloned anywhere.

### Step 1: Build the worker image (once, and again after every worker change)

```bash
git clone https://github.com/saiprasad-kulkarni/sb1-transcode-worker.git   # first time only
cd sb1-transcode-worker
./mvnw clean package
docker build -t skilledit-worker:local .
```

Check it: `docker images | grep skilledit-worker` should list `skilledit-worker   local`.

### Step 2: Start the database

From the root of this repository:

```bash
docker compose up -d
```

This starts two containers:

| Container | What | Address | Login |
|---|---|---|---|
| `my-postgres` | PostgreSQL 16, database `skilled_db` | `localhost:5432` | `postgres` / `mysecretpassword` |
| `my-pgadmin` | pgAdmin web UI | http://localhost:8080 | `admin@admin.com` / `adminpassword` |

Check it: `docker ps` should show both as `Up`. They keep running until you `docker compose down`, so you only do
this after a reboot or after stopping them.

### Step 3: Tell the app where the key is

The default key paths in `catalog-module/src/main/resources/application.yml` point to the owner's machine.
**On the owner's machine, skip this step.** On any other machine, set these two environment variables to your own
path:

| Variable | Value (example) |
|---|---|
| `GCP_CREDENTIALS_LOCATION` | `file:/Users/<you>/my_projects/course-storage-key.json` (note the `file:` prefix) |
| `TRANSCODER_LOCAL_GCP_KEY_PATH` | `/Users/<you>/my_projects/course-storage-key.json` (no prefix) |

In IntelliJ: **Run → Edit Configurations… → SkilleditApplication → Environment variables**, and paste:

```
GCP_CREDENTIALS_LOCATION=file:/Users/<you>/my_projects/course-storage-key.json;TRANSCODER_LOCAL_GCP_KEY_PATH=/Users/<you>/my_projects/course-storage-key.json
```

### Step 4: Run the app

1. Open the `sb1-backend-root` folder in IntelliJ and let Maven finish importing.
2. Open `app-runner/src/main/java/io/skilled/skilledit/SkilleditApplication.java`.
3. Click the green ▶ next to `main` and choose **Run 'SkilleditApplication'**.

On startup, Flyway creates or updates the tables. Then the app connects to GCP and starts listening for worker
results.

### Step 5: Check it works

- The log shows `Loaded GCP credentials for project 'skilledit-dev'` and
  `Transcode status subscriber listening on ...`.
- http://localhost:8081/swagger-ui.html opens. Try `GET /api/v1/category`.
- To test video: create a category, course and section, then follow the [video pipeline](#video-pipeline-end-to-end).
  While a video is transcoding, `docker ps` shows a container called `transcode-<lessonId>-<timestamp>`. It removes
  itself when it's done.

Optional: to try the learner content view before enrollments exist, add `CATALOG_DEV_ALLOW_ALL_ENROLLMENTS=true` to
the environment variables.

### Without IntelliJ (command line)

```bash
./mvnw install -DskipTests          # build all modules
./mvnw -pl app-runner spring-boot:run
```

Export the Step 3 variables in the same terminal first, if you're not on the owner's machine.

### If something goes wrong

| Symptom | Fix |
|---|---|
| Startup fails with `GCP service Account json key not found at: ...` | The key isn't where the app looks. Do Step 3. |
| Startup fails with `Connection refused` to `localhost:5432` | Postgres isn't running. Start Docker Desktop, then Step 2. |
| Port `5432` or `8080` is already in use | Another Postgres or app is using it. Stop it, then Step 2. |
| A new video lesson becomes `FAILED` with `Failed to start transcoding job` | Docker isn't running, or the worker image is missing (Step 1). If the message says docker can't be run, set `TRANSCODER_DOCKER_BINARY=/usr/local/bin/docker` (find the path with `which docker`). |
| A video lesson stays `PROCESSING` for ever | Watch the worker while it runs: `docker logs -f transcode-<lessonId>-...`. If it exits with an error, nothing retries it. Create the lesson again. |
| Swagger UI shows no endpoints | Check `SPRINGDOC_ENABLED` isn't `false`. |

The API is on **http://localhost:8081**, with Swagger UI at http://localhost:8081/swagger-ui.html.

### Configuration

Server, DB and springdoc settings are in `app-runner/src/main/resources/application.yaml`. GCP and transcoder
settings are in `catalog-module/src/main/resources/application.yml`. These environment variables override them:

| Variable | Default | Meaning |
|---|---|---|
| `GCP_PROJECT_ID` | `skilledit-dev` | GCP project |
| `GCP_CREDENTIALS_LOCATION` | a local `file:` path | Service-account key the backend uses |
| `RAW_VIDEO_BUCKET` | `skilledit-raw-videos-dev` | Raw uploads |
| `HLS_VIDEO_BUCKET` | `skilledit-hls-videos-dev` | Transcoded HLS output (private) |
| `TRANSCODER_LAUNCHER` | `local-docker` | How the worker is started |
| `TRANSCODER_LOCAL_IMAGE` | `skilledit-worker:local` | Worker image to run |
| `TRANSCODER_LOCAL_GCP_KEY_PATH` | a local path | Key file mounted into the worker container |
| `TRANSCODER_DOCKER_BINARY` | `docker` | Use an absolute path if your IDE's PATH has no docker |
| `TRANSCODER_STATUS_SUBSCRIPTION` | `core-be-transcode-status-sub-dev` | Pub/Sub subscription for worker events |
| `TRANSCODER_PUBSUB_ENABLED` | `true` | Set to `false` to skip the subscriber (e.g. tests) |
| `CATALOG_DEV_ALLOW_ALL_ENROLLMENTS` | `false` | Set to `true` to treat everyone as enrolled |
| `SPRINGDOC_ENABLED` | `true` | Set to `false` to hide the spec and Swagger UI |

The thumbnails bucket (`skilledit-thumbnails-dev`), the 1 GB video limit and the signed-URL lifetimes are set in the
same file.

---

## Endpoints at a glance

All endpoints are under `/api/v1`. See [`docs/openapi.yaml`](docs/openapi.yaml) or Swagger UI for the details.

| Method | Path | What it does |
|---|---|---|
| GET | `/category` | List categories |
| POST | `/category` | Create a category |
| GET / PATCH / DELETE | `/category/{id}` | Get, update or delete a category |
| POST | `/courses` | Create a course |
| GET | `/courses/upload-url` | Get a thumbnail upload URL |
| GET | `/courses/{courseId}` | Get a course |
| POST | `/courses/{courseId}/publish` | Publish a course (checked for completeness first) |
| POST | `/courses/{courseId}/unpublish` | Unpublish a course |
| GET | `/courses/{courseId}/preview` | Instructor preview of the content (`X-Instructor-Id`) |
| GET | `/courses/{courseId}/content` | Content for an enrolled learner (`X-Learner-Id`) |
| GET / POST | `/courses/{courseId}/sections` | List sections, or add one |
| DELETE | `/courses/{courseId}/sections/{sectionId}` | Delete a section |
| POST | `/sections/{sectionId}/lessons/video/upload-url` | Start a video upload |
| POST | `/sections/{sectionId}/lessons/video` | Create a video lesson from the uploaded file |
| GET | `/lessons/{lessonId}/hls/{path}` | HLS playlist proxy (see [HLS playback](#hls-playback)) |

The sections below go deeper into the API docs, course content access and HLS playback.

## API documentation

The API is described with [OpenAPI 3.1](https://spec.openapis.org/oas/v3.1.0), generated from the code by
[springdoc-openapi](https://springdoc.org).

| What | Where (app running locally) |
|---|---|
| Swagger UI | http://localhost:8081/swagger-ui.html |
| Spec (JSON) | http://localhost:8081/api-docs |
| Spec (YAML) | http://localhost:8081/api-docs.yaml |
| Committed spec | [`docs/openapi.yaml`](docs/openapi.yaml) |

Set `SPRINGDOC_ENABLED=false` to turn off the spec and Swagger UI (for example in production).

### Where the docs live

- **Endpoints**: one `*Api` interface per controller in `catalog-module/.../controller/api/` holds the
  `@Operation`, `@ApiResponse` and `@Parameter` annotations. The controller implements it and keeps only
  routing and validation.
- **Request/response bodies**: `@Schema` on the DTOs in `dto/request` and `dto/response`, and on the enums.
- **Shared parts**: `app-runner/.../config/OpenApiConfig.java` defines the API info, tags and the reusable
  error responses (`#/components/responses/NotFound`, ...). Their names are constants in
  `catalog-module/.../openapi/OpenApiComponents.java`.
- **Errors** follow [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) (`application/problem+json`); the
  documentation-only schemas are in `catalog-module/.../openapi/schema/`.

### Conventions for new endpoints

- Give every operation a stable, unique camelCase `operationId` (`verbNoun`, e.g. `createCourse`): client
  generators name methods after it, so don't rename it casually.
- Write a `summary` and a `description`, and use one of the `@Tag`s defined in `OpenApiConfig`.
- Document every status code the endpoint can return, using the shared error responses
  (`@ApiResponse(responseCode = "404", ref = REF_NOT_FOUND)`). `500` is added to every operation automatically.
- Give each DTO field a `description` and a realistic `example`; mark server-generated fields
  `accessMode = READ_ONLY` and mandatory ones `requiredMode = REQUIRED`.

### Updating the committed spec

Update `docs/openapi.yaml` in the same PR as any API change, so reviewers see the change to the contract:

```sh
./mvnw -pl app-runner -am test -Dtest=OpenApiSpecExportTest -Dsurefire.failIfNoSpecifiedTests=false
npx @stoplight/spectral-cli lint docs/openapi.yaml
```

The test needs Docker (Testcontainers) and the local GCP key, like the other app-runner tests. It also fails
if an operation has no `operationId`, summary, description, tag or `500` response.

## Course content: instructor preview and enrolled learners

| Endpoint | Who | Course status |
|---|---|---|
| `GET /api/v1/courses/{courseId}/preview` (header `X-Instructor-Id`) | The owning instructor | Any (`DRAFT` included) |
| `GET /api/v1/courses/{courseId}/content` (header `X-Learner-Id`) | An enrolled learner | `PUBLISHED` or `ARCHIVED`; `DRAFT` is `404` |

Both return the same `CourseContent` body (`preview` is `true` for the instructor), so the preview shows exactly what a
learner will see. Correct quiz answers, video status and transcode errors are never included. The rules live in
`CourseAccessPolicy`; enrollment is looked up through the `EnrollmentChecker` interface. Until enrollment-module
provides one, nobody is enrolled: set `CATALOG_DEV_ALLOW_ALL_ENROLLMENTS=true` locally to try the learner view.

## HLS playback

`hlsPlaybackUrl` (in the course content and the sections list) is set for every `READY` video lesson, e.g.
`/api/v1/lessons/{lessonId}/hls/master.m3u8`. The backend serves the `.m3u8` playlists from the private HLS bucket
and replaces each segment link with a signed GCS URL, so the player downloads segments directly from GCS.
Rendered playlists are cached for `gcp.storage.hls-playlist-cache-minutes` (default 10), which must stay below
`gcp.storage.read-url-duration-minutes` (default 60).

Every playlist request must send `X-Instructor-Id` or `X-Learner-Id`, and is checked with the same rules as the
course content, even when the playlist is cached. With Shaka Player, add the header to manifest requests only:
segment URLs are already signed, and a custom header there would trigger a CORS preflight that GCS rejects.

```js
player.getNetworkingEngine().registerRequestFilter((type, request) => {
  if (type === shaka.net.NetworkingEngine.RequestType.MANIFEST) {
    request.headers['X-Learner-Id'] = learnerId; // X-Instructor-Id when previewing
  }
});
```

Signed segment URLs expire after `read-url-duration-minutes`. For VOD, Shaka does not re-fetch the playlist, so
after a long pause the frontend should handle the player `error` event with `player.load(url, video.currentTime)`.

Shaka fetches segments cross-origin, so the HLS bucket needs a CORS rule for the frontend origin (one-off setup):

```bash
cat > cors.json <<'JSON'
[{"origin": ["http://localhost:5173"], "method": ["GET"], "responseHeader": ["Content-Type", "Range"], "maxAgeSeconds": 3600}]
JSON
gcloud storage buckets update gs://skilledit-hls-videos-dev --cors-file=cors.json
```

Add your deployed frontend origins to `origin` as needed.

### Why a proxy and not a public HLS bucket

| Concern | Proxy + signed segments (chosen) | Public bucket |
|---|---|---|
| Access control | Checked on every playlist request | None: anyone with the URL can watch |
| Revoking access (unenroll, unpublish) | Immediate for playlists; issued segment URLs expire within 60 min | Not possible without moving the objects |
| Draft videos during instructor preview | Private | Public before launch |
| Backend load | Small: text playlists only, cached; video bytes come from GCS | None |
| Startup latency | One extra backend round trip per playlist | Lowest |
| GCS egress cost | Same | Same |
| Bucket hygiene | Bucket stays private | Public access prevention must be turned off |

For paid courses, access control decides it. A public bucket only makes sense for content meant to be free,
and that can still go through the proxy. A CDN with signed cookies is the next step when traffic needs it.

---

## Database

- PostgreSQL. The schema is managed by **Flyway**. Migrations are in
  `catalog-module/src/main/resources/db/migration` and named `V<yyyyMMddHHmmss>__<description>.sql`.
- Hibernate runs with `ddl-auto: validate`: it never changes the schema, it only checks that the entities match.
  Every entity change needs a new migration.
- Tables cover categories, courses, sections and lessons (with quiz questions and options, and lesson resources). The video columns are the
  raw GCS path, size and content type, `video_status`, the HLS manifest key, the duration and the transcode error.

## Tests

```bash
./mvnw test
```

- `catalog-module` has unit tests for the access policy, mappers, publish validation, HLS playback and the
  transcoding classes.
- `app-runner` has the integration tests (`SkilleditApplicationTests`, `OpenApiSpecExportTest`). They start
  PostgreSQL with **Testcontainers**, so Docker must be running, and they also need the local GCP key.

## Project layout (`catalog-module`)

Package `io.skilled.skilledit`:

| Package | Contents |
|---|---|
| `controller` / `controller/api` | REST controllers, and the `*Api` interfaces that carry the OpenAPI annotations |
| `service/serviceinterface`, `service/serviceimplementation` | Business logic (courses, sections, categories, video, storage, HLS) |
| `domain` | JPA entities: `Category`, `Course`, `Section`, `Lesson`, `QuizQuestion`, `QuizOption` |
| `repository` | Spring Data repositories |
| `dto/request`, `dto/response` | API request and response bodies |
| `mapper` | MapStruct mappers from entities to DTOs |
| `access` | `CourseAccessPolicy` (who may see what), `EnrollmentChecker` |
| `transcode` | Worker launch, Pub/Sub subscriber, applying the transcode result |
| `internal` | Enums: `CourseStatus`, `LessonType`, `VideoStatus` |
| `exception` | Domain exceptions and `CatalogExceptionHandler` (RFC 9457 problem responses) |
| `config`, `properties` | GCP clients and typed settings (`gcp.*`, `transcoder.*`) |
| `openapi` | Shared OpenAPI names and the schemas used only in the docs |
