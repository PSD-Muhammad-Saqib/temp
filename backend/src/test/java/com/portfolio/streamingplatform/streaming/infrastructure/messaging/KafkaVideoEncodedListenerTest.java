package com.portfolio.streamingplatform.streaming.infrastructure.messaging;

import com.portfolio.streamingplatform.shared.events.VideoEncodedEvent;
import com.portfolio.streamingplatform.streaming.application.StreamingService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class KafkaVideoEncodedListenerTest {

    @Mock
    private StreamingService streamingService;

    @InjectMocks
    private KafkaVideoEncodedListener listener;

    @Test
    void shouldRegisterEncodedVideoOnConsume() {
        UUID movieId = UUID.randomUUID();
        VideoEncodedEvent event = new VideoEncodedEvent(movieId, "hls/" + movieId + "/master.m3u8");

        listener.consume(event);

        verify(streamingService).registerEncodedVideo(movieId, "hls/" + movieId + "/master.m3u8");
    }
}
