package com.portfolio.streamingplatform.shared.events;

import java.util.UUID;

public record MovieRenditionReadyEvent(
        UUID movieId,
        String rendition
) {
}
