package com.portfolio.streamingplatform.streaming.api.response;

import java.time.Instant;
import java.util.UUID;

public record StreamingSessionResponse(
        UUID movieId,
        String playbackUrl,
        Instant expiresAt,
        boolean cacheHit
) {
}
