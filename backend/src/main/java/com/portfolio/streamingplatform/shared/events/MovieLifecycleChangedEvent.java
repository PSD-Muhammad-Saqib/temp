package com.portfolio.streamingplatform.shared.events;

import com.portfolio.streamingplatform.content.domain.Movie;
import com.portfolio.streamingplatform.content.domain.VideoStatus;

import java.time.Instant;
import java.util.UUID;

public record MovieLifecycleChangedEvent(
        UUID movieId,
        String lifecycle,
        String title,
        String genre,
        String description,
        VideoStatus status,
        String rawVideoKey,
        String hlsMasterPlaylistKey,
        String failureReason,
        Instant createdAt,
        Instant updatedAt
) {
    public static MovieLifecycleChangedEvent fromMovie(String lifecycle, Movie movie) {
        return new MovieLifecycleChangedEvent(
                movie.getId(),
                lifecycle,
                movie.getTitle(),
                movie.getGenre(),
                movie.getDescription(),
                movie.getStatus(),
                movie.getRawVideoKey(),
                movie.getHlsMasterPlaylistKey(),
                movie.getFailureReason(),
                movie.getCreatedAt(),
                movie.getUpdatedAt()
        );
    }
}
