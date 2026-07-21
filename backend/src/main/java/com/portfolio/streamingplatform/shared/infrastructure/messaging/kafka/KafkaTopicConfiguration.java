package com.portfolio.streamingplatform.shared.infrastructure.messaging.kafka;

import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
@RequiredArgsConstructor
@EnableConfigurationProperties(KafkaTopicsProperties.class)
public class KafkaTopicConfiguration {

    private final KafkaTopicsProperties properties;

    @Bean
    public NewTopic videoUploadedTopic() {
        return TopicBuilder.name(properties.getVideoUploaded())
                .partitions(properties.getVideoUploadedPartitions())
                .replicas(properties.getVideoUploadedReplicas())
                .build();
    }

    @Bean
    public NewTopic videoEncodedTopic() {
        return TopicBuilder.name(properties.getVideoEncoded())
                .partitions(properties.getVideoEncodedPartitions())
                .replicas(properties.getVideoEncodedReplicas())
                .build();
    }
}
