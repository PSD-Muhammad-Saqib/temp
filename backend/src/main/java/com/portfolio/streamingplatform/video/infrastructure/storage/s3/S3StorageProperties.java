package com.portfolio.streamingplatform.video.infrastructure.storage.s3;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "app.storage.s3")
public class S3StorageProperties {

    @NotBlank
    private String bucket;

    @NotBlank
    private String region;

    private String endpoint;
    private String accessKey;
    private String secretKey;
    private boolean pathStyleAccessEnabled = true;

    @NotBlank
    private String rawVideosPrefix = "raw";

    @NotBlank
    private String encodedVideosPrefix = "hls";
}
