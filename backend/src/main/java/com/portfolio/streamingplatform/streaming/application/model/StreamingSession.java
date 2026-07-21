package com.portfolio.streamingplatform.streaming.application.model;

import java.time.Instant;
import java.util.UUID;

public record StreamingSession(
        UUID movieId,
        boolean cacheHit,
        Instant expiresAt
) {
}
