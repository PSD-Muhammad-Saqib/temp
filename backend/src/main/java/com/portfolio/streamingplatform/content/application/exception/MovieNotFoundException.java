package com.portfolio.streamingplatform.content.application.exception;

import java.util.UUID;

public class MovieNotFoundException extends RuntimeException {

    public MovieNotFoundException(UUID movieId) {
        super("Movie not found: " + movieId);
    }
}
