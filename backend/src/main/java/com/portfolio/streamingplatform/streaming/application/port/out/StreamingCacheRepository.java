package com.portfolio.streamingplatform.streaming.application.port.out;

import java.util.Optional;
import java.util.UUID;

public interface StreamingCacheRepository {

    Optional<String> getMasterPlaylistKey(UUID movieId);

    void cacheMasterPlaylistKey(UUID movieId, String masterPlaylistKey);

    Optional<String> getMasterManifest(UUID movieId);

    void cacheMasterManifest(UUID movieId, String manifest);

    Optional<String> getVariantManifest(UUID movieId, String variantName);

    void cacheVariantManifest(UUID movieId, String variantName, String manifest);

    Optional<byte[]> getSegmentBytes(UUID movieId, String variantName, String segmentFileName);

    void cacheSegmentBytes(UUID movieId, String variantName, String segmentFileName, byte[] segmentBytes);

    void invalidateMovieCaches(UUID movieId);
}
