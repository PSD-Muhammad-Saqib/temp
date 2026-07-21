package com.portfolio.streamingplatform.streaming.infrastructure.messaging;

import com.portfolio.streamingplatform.shared.events.VideoEncodedEvent;
import com.portfolio.streamingplatform.streaming.application.StreamingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class KafkaVideoEncodedListener {

    private final StreamingService streamingService;

    @KafkaListener(
            topics = "${app.kafka.topics.video-encoded}",
            groupId = "streaming-module",
            containerFactory = "videoEncodedKafkaListenerContainerFactory"
    )
    public void consume(VideoEncodedEvent event) {
        log.info("Received video.encoded event for movieId={} masterPlaylistKey={}", event.movieId(), event.hlsMasterPlaylistKey());
        streamingService.registerEncodedVideo(event.movieId(), event.hlsMasterPlaylistKey());
    }
}
