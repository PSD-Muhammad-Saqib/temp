package com.portfolio.streamingplatform.content.application;

import com.portfolio.streamingplatform.content.domain.Movie;
import com.portfolio.streamingplatform.shared.events.MovieLifecycleChangedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MovieLifecycleEventPublisher {

    private final ApplicationEventPublisher applicationEventPublisher;

    public void publish(String lifecycle, Movie movie) {
        applicationEventPublisher.publishEvent(MovieLifecycleChangedEvent.fromMovie(lifecycle, movie));
    }
}
