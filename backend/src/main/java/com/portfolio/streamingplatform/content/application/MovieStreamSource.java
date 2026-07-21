package com.portfolio.streamingplatform.content.application;

import com.portfolio.streamingplatform.content.domain.VideoStatus;

import java.util.UUID;

public record MovieStreamSource(
        UUID movieId,
        VideoStatus status,
        String hlsMasterPlaylistKey
) {
}
