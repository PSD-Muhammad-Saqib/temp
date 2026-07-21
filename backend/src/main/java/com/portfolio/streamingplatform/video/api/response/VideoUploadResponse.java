package com.portfolio.streamingplatform.video.api.response;

import com.portfolio.streamingplatform.content.domain.VideoStatus;

import java.util.UUID;

public record VideoUploadResponse(
        UUID movieId,
        String rawVideoKey,
        VideoStatus status
) {
}
