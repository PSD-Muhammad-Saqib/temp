package com.portfolio.streamingplatform.content.api;

import com.portfolio.streamingplatform.content.infrastructure.sse.MovieLifecycleSseBroker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/v1/movies/events")
@RequiredArgsConstructor
@Slf4j
public class MovieLifecycleSseController {

    private final MovieLifecycleSseBroker broker;

    @GetMapping(produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamMovieLifecycle() {
        log.info("Movie lifecycle SSE subscription opened");
        return broker.subscribe();
    }
}
