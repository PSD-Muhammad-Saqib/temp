package com.portfolio.streamingplatform.content.api.response;

import com.portfolio.streamingplatform.content.domain.Movie;
import com.portfolio.streamingplatform.content.domain.VideoStatus;

import java.time.Instant;
import java.util.UUID;

public record MovieResponse(
        UUID id,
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
    public static MovieResponse from(Movie movie) {
        return new MovieResponse(
                movie.getId(),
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
