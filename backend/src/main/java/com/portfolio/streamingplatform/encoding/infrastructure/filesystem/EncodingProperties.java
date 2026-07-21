package com.portfolio.streamingplatform.encoding.infrastructure.filesystem;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "app.encoding.ffmpeg")
public class EncodingProperties {

    @NotBlank
    private String binaryPath = "ffmpeg";

    @NotBlank
    private String workingRoot;

    @Min(1)
    private int segmentDurationSeconds = 10;

    @Min(1)
    private int maxParallelJobs = 2;

    @Min(1)
    private int queueCapacity = 25;
}
