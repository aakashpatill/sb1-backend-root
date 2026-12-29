package io.skilled.skilledit.transcode;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.pubsub.v1.AckReplyConsumer;
import com.google.protobuf.ByteString;
import com.google.pubsub.v1.PubsubMessage;
import io.skilled.skilledit.properties.GcpStorageProperties;
import io.skilled.skilledit.properties.TranscoderProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TranscodeStatusSubscriberTest {

    @Mock
    private LessonTranscodeStatusService statusService;

    @Mock
    private GoogleCredentials credentials;

    @Mock
    private AckReplyConsumer consumer;

    private TranscodeStatusSubscriber subscriber;

    @BeforeEach
    void setUp() {
        GcpStorageProperties gcp = new GcpStorageProperties();
        gcp.setProjectId("test-project");
        subscriber = new TranscodeStatusSubscriber(
                statusService, JsonMapper.builder().build(), credentials, gcp, new TranscoderProperties());
    }

    @Test
    void readyEventIsAppliedAndAcked() {
        UUID courseId = UUID.randomUUID();
        UUID lessonId = UUID.randomUUID();
        when(statusService.applyTranscodeResult(any())).thenReturn(LessonTranscodeStatusService.Outcome.APPLIED);

        subscriber.handle(message("""
                {"courseId":"%s","lessonId":"%s","status":"READY",
                 "hlsManifestUrl":"%s/s/%s/master.m3u8","durationSeconds":6,"errorMessage":null,"extra":1}
                """.formatted(courseId, lessonId, courseId, lessonId)), consumer);

        ArgumentCaptor<TranscodeEventPayload> captor = ArgumentCaptor.forClass(TranscodeEventPayload.class);
        verify(statusService).applyTranscodeResult(captor.capture());
        assertThat(captor.getValue().lessonId()).isEqualTo(lessonId);
        assertThat(captor.getValue().durationSeconds()).isEqualTo(6);
        assertThat(captor.getValue().errorMessage()).isNull();
        verify(consumer).ack();
        verify(consumer, never()).nack();
    }

    @Test
    void malformedJsonIsAckedAsPoisonPill() {
        subscriber.handle(message("{not json"), consumer);

        verifyNoInteractions(statusService);
        verify(consumer).ack();
    }

    @Test
    void unknownStatusIsAcked() {
        subscriber.handle(message("""
                {"lessonId":"%s","status":"WEIRD"}""".formatted(UUID.randomUUID())), consumer);

        verifyNoInteractions(statusService);
        verify(consumer).ack();
    }

    @Test
    void missingLessonIdIsAcked() {
        subscriber.handle(message("{\"status\":\"READY\"}"), consumer);

        verifyNoInteractions(statusService);
        verify(consumer).ack();
    }

    @Test
    void transientFailureIsNacked() {
        when(statusService.applyTranscodeResult(any())).thenThrow(new IllegalStateException("db down"));

        subscriber.handle(message("""
                {"lessonId":"%s","status":"FAILED","errorMessage":"ffmpeg crashed"}""".formatted(UUID.randomUUID())), consumer);

        verify(consumer).nack();
        verify(consumer, never()).ack();
    }

    private static PubsubMessage message(String json) {
        return PubsubMessage.newBuilder().setMessageId("m-1").setData(ByteString.copyFromUtf8(json)).build();
    }
}
