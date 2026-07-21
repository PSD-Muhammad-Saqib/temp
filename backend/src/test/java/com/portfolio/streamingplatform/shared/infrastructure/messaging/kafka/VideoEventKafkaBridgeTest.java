package com.portfolio.streamingplatform.shared.infrastructure.messaging.kafka;

import com.portfolio.streamingplatform.shared.events.VideoEncodedEvent;
import com.portfolio.streamingplatform.shared.events.VideoUploadedEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class VideoEventKafkaBridgeTest {

    @Mock
    private VideoEventKafkaPublisher kafkaPublisher;

    @InjectMocks
    private VideoEventKafkaBridge bridge;

    @Test
    void shouldBridgeUploadedEventToKafkaPublisher() {
        VideoUploadedEvent event = new VideoUploadedEvent(UUID.randomUUID(), "raw/movie/sample.mp4");

        bridge.onVideoUploaded(event);

        verify(kafkaPublisher).publishVideoUploaded(event);
    }

    @Test
    void shouldBridgeEncodedEventToKafkaPublisher() {
        VideoEncodedEvent event = new VideoEncodedEvent(UUID.randomUUID(), "hls/movie/master.m3u8");

        bridge.onVideoEncoded(event);

        verify(kafkaPublisher).publishVideoEncoded(event);
    }
}
