package com.portfolio.streamingplatform.encoding.application.port.out;

import java.nio.file.Path;
import java.util.UUID;

public interface EncodingStorage {

    void downloadRawVideo(String rawVideoKey, Path destination);

    String uploadEncodedVideo(UUID movieId, Path hlsDirectory);

    void deleteEncodedVideo(UUID movieId);
}
