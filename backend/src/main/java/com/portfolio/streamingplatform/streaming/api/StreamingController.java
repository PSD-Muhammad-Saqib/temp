package com.portfolio.streamingplatform.streaming.api;

import com.portfolio.streamingplatform.streaming.api.response.StreamingSessionResponse;
import com.portfolio.streamingplatform.streaming.application.StreamingService;
import com.portfolio.streamingplatform.streaming.application.model.StreamingSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.time.Duration;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@Slf4j
public class StreamingController {

    private static final MediaType HLS_MEDIA_TYPE = MediaType.parseMediaType("application/vnd.apple.mpegurl");

    private final StreamingService streamingService;
    private final com.portfolio.streamingplatform.streaming.application.StreamingProperties streamingProperties;

    @GetMapping("/api/v1/movies/{movieId}/stream")
    public StreamingSessionResponse createStreamingSession(@PathVariable UUID movieId) {
        log.info("Streaming session request received movieId={}", movieId);
        StreamingSession session = streamingService.initializeSession(movieId);
        String playbackUrl = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/v1/streams/{movieId}/master.m3u8")
                .buildAndExpand(movieId)
                .toUriString();

        return new StreamingSessionResponse(
                session.movieId(),
                playbackUrl,
                session.expiresAt(),
                session.cacheHit()
        );
    }

    @GetMapping("/api/v1/streams/{movieId}/master.m3u8")
    public ResponseEntity<String> getMasterPlaylist(@PathVariable UUID movieId) {
        log.info("Master playlist request received movieId={}", movieId);
        return hlsResponse(streamingService.getMasterPlaylist(movieId), streamingProperties.getPlaylistResponseCacheTtl());
    }

    @GetMapping("/api/v1/streams/{movieId}/variants/{variantName}.m3u8")
    public ResponseEntity<String> getVariantPlaylist(
            @PathVariable UUID movieId,
            @PathVariable String variantName
    ) {
        log.info("Variant playlist request received movieId={} variantName={}", movieId, variantName);
        return hlsResponse(streamingService.getVariantPlaylist(movieId, variantName), streamingProperties.getPlaylistResponseCacheTtl());
    }

    @GetMapping("/api/v1/streams/{movieId}/variants/{variantName}/segments/{segmentFileName:.+}")
    public ResponseEntity<byte[]> getSegment(
            @PathVariable UUID movieId,
            @PathVariable String variantName,
            @PathVariable String segmentFileName
    ) {
        log.info("Segment request received movieId={} variantName={} segmentFileName={}",
                movieId, variantName, segmentFileName);

        return ResponseEntity.status(HttpStatus.OK)
                .header(HttpHeaders.CONTENT_TYPE, "video/mp2t")
                .header(HttpHeaders.CACHE_CONTROL, cacheControlValue(streamingProperties.getSegmentResponseCacheTtl()))
                .body(streamingService.getSegment(movieId, variantName, segmentFileName));
    }

    private ResponseEntity<String> hlsResponse(String body, Duration cacheTtl) {
        return ResponseEntity.status(HttpStatus.OK)
                .header(HttpHeaders.CONTENT_TYPE, HLS_MEDIA_TYPE.toString())
                .header(HttpHeaders.CACHE_CONTROL, cacheControlValue(cacheTtl))
                .body(body);
    }

    private String cacheControlValue(Duration cacheTtl) {
        return "public, max-age=" + cacheTtl.toSeconds();
    }
}
