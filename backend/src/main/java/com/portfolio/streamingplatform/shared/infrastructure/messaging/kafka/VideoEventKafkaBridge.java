package com.portfolio.streamingplatform.shared.infrastructure.messaging.kafka;

import com.portfolio.streamingplatform.shared.events.VideoEncodedEvent;
import com.portfolio.streamingplatform.shared.events.VideoUploadedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@Slf4j
@RequiredArgsConstructor
public class VideoEventKafkaBridge {

    private final VideoEventKafkaPublisher kafkaPublisher;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onVideoUploaded(VideoUploadedEvent event) {
        log.info("Bridging VideoUploadedEvent for movieId={} to Kafka", event.movieId());
        kafkaPublisher.publishVideoUploaded(event);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onVideoEncoded(VideoEncodedEvent event) {
        log.info("Bridging VideoEncodedEvent for movieId={} to Kafka", event.movieId());
        kafkaPublisher.publishVideoEncoded(event);
    }
}
