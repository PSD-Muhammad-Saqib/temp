package com.portfolio.streamingplatform.streaming.application;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "app.streaming")
public class StreamingProperties {

    @NotNull
    private Duration cacheTtl = Duration.ofMinutes(55);

    @NotNull
    private Duration presignedUrlTtl = Duration.ofMinutes(60);

    @NotNull
    private Duration segmentCacheTtl = Duration.ofMinutes(5);

    @NotNull
    private Duration playlistResponseCacheTtl = Duration.ofSeconds(30);

    @NotNull
    private Duration segmentResponseCacheTtl = Duration.ofMinutes(5);
}
