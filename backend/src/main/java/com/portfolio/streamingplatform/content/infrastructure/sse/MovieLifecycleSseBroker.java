package com.portfolio.streamingplatform.content.infrastructure.sse;

import com.portfolio.streamingplatform.content.api.response.MovieLifecycleSseResponse;
import com.portfolio.streamingplatform.content.api.response.MovieRenditionSseResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Slf4j
public class MovieLifecycleSseBroker {

    private final Map<UUID, SseEmitter> emitters = new ConcurrentHashMap<>();

    public SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(0L);
        UUID emitterId = UUID.randomUUID();
        emitters.put(emitterId, emitter);

        emitter.onCompletion(() -> discardEmitter(emitterId));
        emitter.onTimeout(() -> discardEmitter(emitterId));
        emitter.onError(ex -> discardEmitter(emitterId));

        try {
            emitter.send(SseEmitter.event()
                    .name("connected")
                    .data("movie-lifecycle-stream-ready"));
        } catch (IOException ex) {
            log.warn("Failed to initialize SSE stream emitterId={}", emitterId, ex);
            discardEmitter(emitterId);
        }

        return emitter;
    }

    public void broadcast(MovieLifecycleSseResponse payload) {
        emitters.forEach((emitterId, emitter) -> {
            try {
                emitter.send(SseEmitter.event()
                        .name("movie-lifecycle")
                        .id(payload.movie().id().toString() + ":" + payload.lifecycle() + ":" + payload.movie().updatedAt())
                        .data(payload));
            } catch (Exception ex) {
                log.warn("Removing failed SSE emitter emitterId={}", emitterId, ex);
                discardEmitter(emitterId);
            }
        });
    }

    public void broadcast(MovieRenditionSseResponse payload) {
        emitters.forEach((emitterId, emitter) -> {
            try {
                emitter.send(SseEmitter.event()
                        .name("movie-rendition-ready")
                        .id(payload.movieId() + ":rendition:" + payload.rendition())
                        .data(payload));
            } catch (Exception ex) {
                log.warn("Removing failed SSE emitter emitterId={}", emitterId, ex);
                discardEmitter(emitterId);
            }
        });
    }

    private void discardEmitter(UUID emitterId) {
        emitters.remove(emitterId);
    }
}
