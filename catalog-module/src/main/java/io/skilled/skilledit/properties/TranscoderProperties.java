package io.skilled.skilledit.properties;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

@Data
@Validated
@Configuration
@ConfigurationProperties(prefix = "transcoder")
public class TranscoderProperties {

    /** Which TranscodeJobLauncher runs the worker. */
    @NotBlank(message = "transcoder.launcher must be configured")
    private String launcher = "local-docker";

    /** Pull subscription that receives the worker's READY / FAILED events. */
    @NotBlank(message = "transcoder.status-subscription must be configured")
    private String statusSubscription = "core-be-transcode-status-sub-dev";

    @Valid
    @NotNull
    private PubSubConfig pubsub = new PubSubConfig();

    @Valid
    @NotNull
    private LocalConfig local = new LocalConfig();

    @Data
    public static class PubSubConfig {
        private boolean enabled = true;
    }

    @Data
    public static class LocalConfig {

        @NotBlank(message = "transcoder.local.image must be configured")
        private String image = "skilledit-worker:local";

        @NotBlank(message = "transcoder.local.gcp-key-path must be configured")
        private String gcpKeyPath;

        @NotBlank
        private String dockerBinary = "docker";

        @Min(value = 1, message = "Upload concurrency must be at least 1")
        private int uploadConcurrency = 4;

        @Min(value = 1, message = "Launch timeout must be at least 1 second")
        private long launchTimeoutSeconds = 30;
    }
}
