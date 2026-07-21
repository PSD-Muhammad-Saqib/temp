package com.portfolio.streamingplatform.video.infrastructure.events;

import com.portfolio.streamingplatform.shared.events.VideoUploadedEvent;
import com.portfolio.streamingplatform.video.application.port.out.VideoUploadEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class SpringVideoUploadEventPublisher implements VideoUploadEventPublisher {

    private final ApplicationEventPublisher applicationEventPublisher;

    @Override
    public void publish(UUID movieId, String rawVideoKey) {
        applicationEventPublisher.publishEvent(new VideoUploadedEvent(movieId, rawVideoKey));
    }
}
