package com.portfolio.streamingplatform.shared.infrastructure.messaging.kafka;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "app.kafka.topics")
public class KafkaTopicsProperties {

    @NotBlank
    private String videoUploaded;

    @Min(1)
    private int videoUploadedPartitions = 3;

    @Min(1)
    private short videoUploadedReplicas = 1;

    @NotBlank
    private String videoEncoded;

    @Min(1)
    private int videoEncodedPartitions = 3;

    @Min(1)
    private short videoEncodedReplicas = 1;
}
