package com.portfolio.streamingplatform.content.infrastructure.sse;

import com.portfolio.streamingplatform.content.api.response.MovieLifecycleSseResponse;
import com.portfolio.streamingplatform.content.api.response.MovieRenditionSseResponse;
import com.portfolio.streamingplatform.shared.events.MovieLifecycleChangedEvent;
import com.portfolio.streamingplatform.shared.events.MovieRenditionReadyEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MovieLifecycleSseEventRelay {

    private final MovieLifecycleSseBroker broker;

    @EventListener
    public void onMovieLifecycleChanged(MovieLifecycleChangedEvent event) {
        broker.broadcast(MovieLifecycleSseResponse.from(event));
    }

    @EventListener
    public void onMovieRenditionReady(MovieRenditionReadyEvent event) {
        broker.broadcast(MovieRenditionSseResponse.from(event));
    }
}
