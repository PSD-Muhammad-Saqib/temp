package com.portfolio.streamingplatform.video.application.port.out;

import java.util.UUID;

public interface VideoUploadEventPublisher {

    void publish(UUID movieId, String rawVideoKey);
}
