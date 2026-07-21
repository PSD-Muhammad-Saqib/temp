package com.portfolio.streamingplatform.content.api.response;

import com.portfolio.streamingplatform.shared.events.MovieLifecycleChangedEvent;

public record MovieLifecycleSseResponse(
        String lifecycle,
        MovieResponse movie
) {
    public static MovieLifecycleSseResponse from(MovieLifecycleChangedEvent event) {
        return new MovieLifecycleSseResponse(
                event.lifecycle(),
                new MovieResponse(
                        event.movieId(),
                        event.title(),
                        event.genre(),
                        event.description(),
                        event.status(),
                        event.rawVideoKey(),
                        event.hlsMasterPlaylistKey(),
                        event.failureReason(),
                        event.createdAt(),
                        event.updatedAt()
                )
        );
    }
}
