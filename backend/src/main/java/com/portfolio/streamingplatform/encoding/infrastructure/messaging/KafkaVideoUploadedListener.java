package com.portfolio.streamingplatform.encoding.infrastructure.messaging;

import com.portfolio.streamingplatform.encoding.application.EncodingJobCoordinator;
import com.portfolio.streamingplatform.shared.events.VideoUploadedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class KafkaVideoUploadedListener {

    private final EncodingJobCoordinator encodingJobCoordinator;

    @KafkaListener(
            topics = "${app.kafka.topics.video-uploaded}",
            groupId = "encoding-module",
            containerFactory = "videoUploadedKafkaListenerContainerFactory"
    )
    public void consume(VideoUploadedEvent event) {
        log.info("Received video.uploaded event for movieId={} rawVideoKey={}", event.movieId(), event.rawVideoKey());
        encodingJobCoordinator.queue(event);
    }
}
