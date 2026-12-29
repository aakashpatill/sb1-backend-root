package io.skilled.skilledit;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Checks that every operation is documented, then writes the spec to {@code docs/openapi.yaml} so API changes
 * show up in PR diffs. Run after changing an endpoint or DTO and commit the updated file.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = {
        "transcoder.pubsub.enabled=false",
        // Fixed, so the committed file does not depend on the machine that generated it
        "app.openapi.server-url=http://localhost:8081"
})
@AutoConfigureMockMvc
class OpenApiSpecExportTest {

    private static final Set<String> HTTP_METHODS = Set.of("get", "put", "post", "delete", "patch", "head", "options");

    @Autowired
    private MockMvc mockMvc;

    @Test
    void everyOperationIsDocumented() throws Exception {
        String json = mockMvc.perform(get("/api-docs"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode spec = new ObjectMapper().readTree(json);

        assertThat(spec.path("openapi").asText()).startsWith("3.1");
        List<String> problems = new ArrayList<>();
        Set<String> operationIds = new HashSet<>();
        spec.path("paths").properties().forEach(path -> path.getValue().properties().forEach(op -> {
            if (!HTTP_METHODS.contains(op.getKey())) {
                return;
            }
            String where = op.getKey().toUpperCase() + " " + path.getKey();
            JsonNode operation = op.getValue();
            String operationId = operation.path("operationId").asText("");
            if (operationId.isEmpty() || !operationIds.add(operationId)) {
                problems.add(where + ": missing or duplicate operationId");
            }
            if (operation.path("summary").asText("").isBlank()) {
                problems.add(where + ": missing summary");
            }
            if (operation.path("description").asText("").isBlank()) {
                problems.add(where + ": missing description");
            }
            if (operation.path("tags").isEmpty()) {
                problems.add(where + ": missing tag");
            }
            if (!operation.path("responses").has("500")) {
                problems.add(where + ": missing 500 response");
            }
        }));
        assertThat(operationIds).isNotEmpty();
        assertThat(problems).isEmpty();
    }

    @Test
    void exportSpec() throws Exception {
        String yaml = mockMvc.perform(get("/api-docs.yaml"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        Path target = repositoryRoot().resolve("docs").resolve("openapi.yaml");
        Files.createDirectories(target.getParent());
        Files.writeString(target, yaml, StandardCharsets.UTF_8);
    }

    /** Maven runs tests from the module folder, IDEs often from the repository root. */
    private static Path repositoryRoot() {
        Path dir = Path.of("").toAbsolutePath();
        while (dir != null && !Files.exists(dir.resolve("mvnw"))) {
            dir = dir.getParent();
        }
        if (dir == null) {
            throw new IllegalStateException("Could not find the repository root (the folder with mvnw)");
        }
        return dir;
    }
}
