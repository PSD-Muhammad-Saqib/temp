package com.portfolio.streamingplatform.shared.infrastructure.ratelimiting;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@ConfigurationProperties(prefix = "app.rate-limiting")
@Validated
@Getter
@Setter
public class RateLimitProperties {

    @Valid
    private BucketProperties login = new BucketProperties(5, 5, 1);

    @Valid
    private BucketProperties admin = new BucketProperties(30, 30, 1);

    @Getter
    @Setter
    public static class BucketProperties {

        @Min(1)
        private int capacity;

        @Min(1)
        private int refillTokens;

        @Min(1)
        private int refillDurationMinutes;

        public BucketProperties() {
        }

        public BucketProperties(int capacity, int refillTokens, int refillDurationMinutes) {
            this.capacity = capacity;
            this.refillTokens = refillTokens;
            this.refillDurationMinutes = refillDurationMinutes;
        }
    }
}
