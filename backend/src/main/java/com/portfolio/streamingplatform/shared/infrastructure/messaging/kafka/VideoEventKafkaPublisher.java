package com.portfolio.streamingplatform.shared.infrastructure.messaging.kafka;

import com.portfolio.streamingplatform.shared.events.VideoEncodedEvent;
import com.portfolio.streamingplatform.shared.events.VideoUploadedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class VideoEventKafkaPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final KafkaTopicsProperties topicsProperties;

    public void publishVideoUploaded(VideoUploadedEvent event) {
        publish(topicsProperties.getVideoUploaded(), event.movieId().toString(), event);
    }

    public void publishVideoEncoded(VideoEncodedEvent event) {
        publish(topicsProperties.getVideoEncoded(), event.movieId().toString(), event);
    }

    private void publish(String topic, String key, Object event) {
        kafkaTemplate.send(topic, key, event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish event to topic={} key={}", topic, key, ex);
                        return;
                    }
                    log.info(
                            "Published event to topic={} key={} partition={} offset={}",
                            topic,
                            key,
                            result.getRecordMetadata().partition(),
                            result.getRecordMetadata().offset()
                    );
                });
    }
}
