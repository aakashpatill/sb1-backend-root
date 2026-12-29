# sb1-backend-root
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
