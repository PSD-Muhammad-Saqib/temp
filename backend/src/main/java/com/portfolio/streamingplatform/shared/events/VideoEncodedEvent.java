package com.portfolio.streamingplatform.shared.events;

import java.util.UUID;

public record VideoEncodedEvent(
        UUID movieId,
        String hlsMasterPlaylistKey
) {
}
