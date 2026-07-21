package com.portfolio.streamingplatform.video.application.command;

import java.io.InputStream;
import java.util.UUID;

public record UploadVideoCommand(
        UUID movieId,
        String originalFilename,
        String contentType,
        long contentLength,
        InputStream inputStream
) {
}
