package com.portfolio.streamingplatform.streaming.application.exception;

import java.util.UUID;

public class StreamingNotReadyException extends RuntimeException {

    public StreamingNotReadyException(UUID movieId, String reason) {
        super("Movie %s is not ready for streaming: %s".formatted(movieId, reason));
    }
}
