package com.portfolio.streamingplatform.shared.events;

import java.util.UUID;

public record VideoUploadedEvent(
        UUID movieId,
        String rawVideoKey
) {
}
