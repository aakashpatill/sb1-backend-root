package io.skilled.skilledit.transcode;

import com.google.api.gax.batching.FlowControlSettings;
import com.google.api.gax.core.FixedCredentialsProvider;
import com.google.api.core.ApiService;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.pubsub.v1.AckReplyConsumer;
import com.google.cloud.pubsub.v1.Subscriber;
import com.google.common.util.concurrent.MoreExecutors;
import com.google.pubsub.v1.ProjectSubscriptionName;
import com.google.pubsub.v1.PubsubMessage;
import io.skilled.skilledit.properties.GcpStorageProperties;
import io.skilled.skilledit.properties.TranscoderProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Pulls the worker's READY / FAILED events and applies them to the lesson.
 * Ack: applied, unknown lesson, duplicate, or a message that can never be processed (poison pill).
 * Nack: transient failure (e.g. database down), so Pub/Sub redelivers until the DLQ limit.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "transcoder.pubsub.enabled", havingValue = "true", matchIfMissing = true)
public class TranscodeStatusSubscriber implements SmartLifecycle {

    private static final long MAX_OUTSTANDING_MESSAGES = 10;
    private static final long SHUTDOWN_TIMEOUT_SECONDS = 30;

    private final LessonTranscodeStatusService statusService;
    private final JsonMapper jsonMapper;
    private final GoogleCredentials gcpCredentials;
    private final ProjectSubscriptionName subscriptionName;

    private volatile Subscriber subscriber;

    public TranscodeStatusSubscriber(LessonTranscodeStatusService statusService,
                                     JsonMapper jsonMapper,
                                     GoogleCredentials gcpCredentials,
                                     GcpStorageProperties gcpStorageProperties,
                                     TranscoderProperties transcoderProperties) {
        this.statusService = statusService;
        this.jsonMapper = jsonMapper;
        this.gcpCredentials = gcpCredentials;
        this.subscriptionName = ProjectSubscriptionName.of(
                gcpStorageProperties.getProjectId(), transcoderProperties.getStatusSubscription());
    }

    @Override
    public void start() {
        Subscriber created = Subscriber.newBuilder(subscriptionName, this::handle)
                .setCredentialsProvider(FixedCredentialsProvider.create(gcpCredentials))
                .setFlowControlSettings(FlowControlSettings.newBuilder()
                        .setMaxOutstandingElementCount(MAX_OUTSTANDING_MESSAGES)
                        .build())
                .build();
        created.addListener(new ApiService.Listener() {
            @Override
            public void failed(ApiService.State from, Throwable failure) {
                log.error("Transcode status subscriber on {} stopped with an error (was {}); "
                        + "restart the application to resume", subscriptionName, from, failure);
            }
        }, MoreExecutors.directExecutor());

        created.startAsync().awaitRunning();
        subscriber = created;
        log.info("Transcode status subscriber listening on {}", subscriptionName);
    }

    @Override
    public void stop() {
        Subscriber current = subscriber;
        if (current == null) {
            return;
        }
        subscriber = null;
        try {
            current.stopAsync().awaitTerminated(SHUTDOWN_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            log.info("Transcode status subscriber on {} stopped", subscriptionName);
        } catch (TimeoutException ex) {
            log.warn("Transcode status subscriber on {} did not stop within {}s",
                    subscriptionName, SHUTDOWN_TIMEOUT_SECONDS);
        } catch (IllegalStateException ex) {
            log.warn("Transcode status subscriber on {} had already failed", subscriptionName, ex);
        }
    }

    @Override
    public boolean isRunning() {
        return subscriber != null;
    }

    void handle(PubsubMessage message, AckReplyConsumer consumer) {
        String messageId = message.getMessageId();
        log.info("Received transcode event {} (attributes {}): {}",
                messageId, message.getAttributesMap(), message.getData().toStringUtf8());

        TranscodeEventPayload event;
        try {
            event = jsonMapper.readValue(message.getData().toByteArray(), TranscodeEventPayload.class);
        } catch (JacksonException ex) {
            log.error("Dropping malformed transcode event {}: {} (payload: {})",
                    messageId, ex.getOriginalMessage(), message.getData().toStringUtf8());
            consumer.ack();
            return;
        }

        if (event == null || event.lessonId() == null || !(event.isReady() || event.isFailed())) {
            log.error("Dropping invalid transcode event {}: {}", messageId, message.getData().toStringUtf8());
            consumer.ack();
            return;
        }

        try {
            LessonTranscodeStatusService.Outcome outcome = statusService.applyTranscodeResult(event);
            log.info("Transcode event {} ({} for lesson {}): {}", messageId, event.status(), event.lessonId(), outcome);
            consumer.ack();
        } catch (RuntimeException ex) {
            log.error("Failed to apply transcode event {} for lesson {}; will be redelivered",
                    messageId, event.lessonId(), ex);
            consumer.nack();
        }
    }
}
