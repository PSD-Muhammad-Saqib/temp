package com.portfolio.streamingplatform.streaming.application;

import com.portfolio.streamingplatform.content.application.ContentService;
import com.portfolio.streamingplatform.content.application.MovieStreamSource;
import com.portfolio.streamingplatform.content.domain.VideoStatus;
import com.portfolio.streamingplatform.streaming.application.exception.StreamingNotReadyException;
import com.portfolio.streamingplatform.streaming.application.model.StreamingSession;
import com.portfolio.streamingplatform.streaming.application.port.out.StreamingCacheRepository;
import com.portfolio.streamingplatform.streaming.application.port.out.StreamingPlaylistStorage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class StreamingService {

    private static final String MASTER_PLAYLIST_NAME = "master.m3u8";

    private final ContentService contentService;
    private final StreamingCacheRepository cacheRepository;
    private final StreamingPlaylistStorage playlistStorage;
    private final StreamingProperties properties;

    public StreamingSession initializeSession(UUID movieId) {
        boolean cacheHit = cacheRepository.getMasterManifest(movieId).isPresent();
        getMasterPlaylist(movieId);
        log.info("Initialized streaming session movieId={} masterManifestCacheHit={}", movieId, cacheHit);
        return new StreamingSession(movieId, cacheHit, Instant.now().plus(properties.getCacheTtl()));
    }

    public String getMasterPlaylist(UUID movieId) {
        return cacheRepository.getMasterManifest(movieId)
                .map(cached -> {
                    log.info("Serving cached master playlist movieId={}", movieId);
                    return cached;
                })
                .orElseGet(() -> {
                    String masterKey = resolveMasterPlaylistKey(movieId);
                    String original = playlistStorage.readTextObject(masterKey);
                    String rewritten = rewriteMasterPlaylist(movieId, original);
                    cacheRepository.cacheMasterManifest(movieId, rewritten);
                    log.info("Cached rewritten master playlist movieId={} masterKey={}", movieId, masterKey);
                    return rewritten;
                });
    }

    public String getVariantPlaylist(UUID movieId, String variantName) {
        return cacheRepository.getVariantManifest(movieId, variantName)
                .map(cached -> {
                    log.info("Serving cached variant playlist movieId={} variantName={}", movieId, variantName);
                    return cached;
                })
                .orElseGet(() -> {
                    String variantKey = resolveVariantPlaylistKey(movieId, variantName);
                    String original = playlistStorage.readTextObject(variantKey);
                    String rewritten = rewriteVariantPlaylist(movieId, variantName, original);
                    cacheRepository.cacheVariantManifest(movieId, variantName, rewritten);
                    log.info("Cached rewritten variant playlist movieId={} variantName={} variantKey={}", movieId, variantName, variantKey);
                    return rewritten;
                });
    }

    public byte[] getSegment(UUID movieId, String variantName, String segmentFileName) {
        return cacheRepository.getSegmentBytes(movieId, variantName, segmentFileName)
                .map(cached -> {
                    log.info("Serving cached stream segment movieId={} variantName={} segmentFileName={}",
                            movieId, variantName, segmentFileName);
                    return cached;
                })
                .orElseGet(() -> {
                    String objectKey = resolveVariantSegmentKey(movieId, variantName, segmentFileName);
                    log.info("Serving stream segment from storage movieId={} variantName={} segmentFileName={} objectKey={}",
                            movieId, variantName, segmentFileName, objectKey);
                    byte[] segmentBytes = playlistStorage.readBinaryObject(objectKey);
                    cacheRepository.cacheSegmentBytes(movieId, variantName, segmentFileName, segmentBytes);
                    return segmentBytes;
                });
    }

    public void registerEncodedVideo(UUID movieId, String hlsMasterPlaylistKey) {
        cacheRepository.cacheMasterPlaylistKey(movieId, hlsMasterPlaylistKey);
        cacheRepository.invalidateMovieCaches(movieId);
        log.info("Registered encoded video movieId={} hlsMasterPlaylistKey={} and invalidated caches", movieId, hlsMasterPlaylistKey);
    }

    private String resolveMasterPlaylistKey(UUID movieId) {
        Optional<String> cached = cacheRepository.getMasterPlaylistKey(movieId);
        if (cached.isPresent()) {
            log.info("Resolved master playlist key from cache movieId={} masterKey={}", movieId, cached.get());
            return cached.get();
        }

        MovieStreamSource source = contentService.getMovieStreamSource(movieId);
        if (source.status() != VideoStatus.READY || source.hlsMasterPlaylistKey() == null || source.hlsMasterPlaylistKey().isBlank()) {
            throw new StreamingNotReadyException(movieId, source.status().name());
        }

        cacheRepository.cacheMasterPlaylistKey(movieId, source.hlsMasterPlaylistKey());
        log.info("Resolved master playlist key from content module movieId={} masterKey={}", movieId, source.hlsMasterPlaylistKey());
        return source.hlsMasterPlaylistKey();
    }

    private String resolveVariantPlaylistKey(UUID movieId, String variantName) {
        String masterKey = resolveMasterPlaylistKey(movieId);
        String prefix = masterKey.substring(0, masterKey.lastIndexOf('/'));
        return prefix + "/" + variantName + "/playlist.m3u8";
    }

    private String rewriteMasterPlaylist(UUID movieId, String originalPlaylist) {
        StringBuilder rewritten = new StringBuilder();
        for (String line : originalPlaylist.split("\\R", -1)) {
            if (line.isBlank() || line.startsWith("#")) {
                rewritten.append(line);
            } else {
                String variantName = extractVariantName(line);
                rewritten.append("/api/v1/streams/")
                        .append(movieId)
                        .append("/variants/")
                        .append(variantName)
                        .append(".m3u8");
            }
            rewritten.append(System.lineSeparator());
        }
        return rewritten.toString();
    }

    private String resolveVariantSegmentKey(UUID movieId, String variantName, String segmentFileName) {
        String masterKey = resolveMasterPlaylistKey(movieId);
        String prefix = masterKey.substring(0, masterKey.lastIndexOf('/'));
        return prefix + "/" + variantName + "/" + segmentFileName;
    }

    private String rewriteVariantPlaylist(UUID movieId, String variantName, String originalPlaylist) {
        StringBuilder rewritten = new StringBuilder();
        for (String line : originalPlaylist.split("\\R", -1)) {
            if (line.isBlank() || line.startsWith("#")) {
                rewritten.append(line);
            } else {
                rewritten.append("/api/v1/streams/")
                        .append(movieId)
                        .append("/variants/")
                        .append(variantName)
                        .append("/segments/")
                        .append(UriUtils.encodePathSegment(line, StandardCharsets.UTF_8));
            }
            rewritten.append(System.lineSeparator());
        }
        return rewritten.toString();
    }

    private String extractVariantName(String line) {
        int slashIndex = line.indexOf('/');
        if (slashIndex <= 0) {
            throw new IllegalStateException("Unexpected master playlist variant line: " + line);
        }
        return line.substring(0, slashIndex);
    }
}
