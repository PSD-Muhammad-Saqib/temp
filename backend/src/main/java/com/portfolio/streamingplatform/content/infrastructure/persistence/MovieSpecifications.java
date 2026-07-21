package com.portfolio.streamingplatform.content.infrastructure.persistence;

import com.portfolio.streamingplatform.content.domain.Movie;
import com.portfolio.streamingplatform.content.domain.VideoStatus;
import org.springframework.data.jpa.domain.Specification;

public final class MovieSpecifications {

    private MovieSpecifications() {
    }

    public static Specification<Movie> withFilters(String title, String genre, VideoStatus status) {
        return Specification.allOf(
                titleContains(title),
                genreEquals(genre),
                hasStatus(status)
        );
    }

    private static Specification<Movie> titleContains(String title) {
        return (root, query, criteriaBuilder) -> {
            if (title == null || title.isBlank()) {
                return null;
            }
            return criteriaBuilder.like(
                    criteriaBuilder.lower(root.get("title")),
                    "%" + title.toLowerCase() + "%"
            );
        };
    }

    private static Specification<Movie> genreEquals(String genre) {
        return (root, query, criteriaBuilder) -> {
            if (genre == null || genre.isBlank()) {
                return null;
            }
            return criteriaBuilder.equal(
                    criteriaBuilder.lower(root.get("genre")),
                    genre.toLowerCase()
            );
        };
    }

    private static Specification<Movie> hasStatus(VideoStatus status) {
        return (root, query, criteriaBuilder) -> status == null
                ? null
                : criteriaBuilder.equal(root.get("status"), status);
    }
}
