package com.portfolio.streamingplatform.content.api.response;

import com.portfolio.streamingplatform.shared.events.MovieRenditionReadyEvent;

public record MovieRenditionSseResponse(
        String movieId,
        String rendition,
        String status
) {
    public static MovieRenditionSseResponse from(MovieRenditionReadyEvent event) {
        return new MovieRenditionSseResponse(
                event.movieId().toString(),
                event.rendition(),
                "READY"
        );
    }
}
