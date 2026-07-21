package com.portfolio.streamingplatform.shared.infrastructure.messaging.kafka;

import com.portfolio.streamingplatform.shared.events.VideoEncodedEvent;
import com.portfolio.streamingplatform.shared.events.VideoUploadedEvent;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.listener.ContainerProperties;

import java.util.HashMap;
import java.util.Map;

@Configuration
@EnableKafka
public class KafkaListenerConfiguration {

    @Bean
    public ConsumerFactory<String, VideoUploadedEvent> videoUploadedConsumerFactory(KafkaProperties kafkaProperties) {
        Map<String, Object> properties = new HashMap<>(kafkaProperties.buildConsumerProperties());

        return new DefaultKafkaConsumerFactory<>(
                properties,
                new StringDeserializer(),
                new org.springframework.kafka.support.serializer.JsonDeserializer<>(VideoUploadedEvent.class)
        );
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, VideoUploadedEvent> videoUploadedKafkaListenerContainerFactory(
            ConsumerFactory<String, VideoUploadedEvent> videoUploadedConsumerFactory
    ) {
        ConcurrentKafkaListenerContainerFactory<String, VideoUploadedEvent> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(videoUploadedConsumerFactory);
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.RECORD);
        return factory;
    }

    @Bean
    public ConsumerFactory<String, VideoEncodedEvent> videoEncodedConsumerFactory(KafkaProperties kafkaProperties) {
        Map<String, Object> properties = new HashMap<>(kafkaProperties.buildConsumerProperties());

        return new DefaultKafkaConsumerFactory<>(
                properties,
                new StringDeserializer(),
                new org.springframework.kafka.support.serializer.JsonDeserializer<>(VideoEncodedEvent.class)
        );
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, VideoEncodedEvent> videoEncodedKafkaListenerContainerFactory(
            ConsumerFactory<String, VideoEncodedEvent> videoEncodedConsumerFactory
    ) {
        ConcurrentKafkaListenerContainerFactory<String, VideoEncodedEvent> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(videoEncodedConsumerFactory);
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.RECORD);
        return factory;
    }
}
