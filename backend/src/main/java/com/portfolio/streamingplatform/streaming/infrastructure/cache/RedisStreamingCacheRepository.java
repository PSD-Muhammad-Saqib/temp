package com.portfolio.streamingplatform.streaming.infrastructure.cache;

import com.portfolio.streamingplatform.streaming.application.StreamingProperties;
import com.portfolio.streamingplatform.streaming.application.port.out.StreamingCacheRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Base64;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
public class RedisStreamingCacheRepository implements StreamingCacheRepository {

    private static final String SOURCE_KEY_PREFIX = "stream:source:";
    private static final String MANIFEST_MASTER_PREFIX = "stream:manifest:master:";
    private static final String MANIFEST_VARIANT_PREFIX = "stream:manifest:variant:";
    private static final String SEGMENT_PREFIX = "stream:segment:";
    private static final String INDEX_PREFIX = "stream:index:";

    private final StringRedisTemplate redisTemplate;
    private final StreamingProperties properties;

    @Override
    public Optional<String> getMasterPlaylistKey(UUID movieId) {
        return Optional.ofNullable(redisTemplate.opsForValue().get(sourceKey(movieId)));
    }

    @Override
    public void cacheMasterPlaylistKey(UUID movieId, String masterPlaylistKey) {
        redisTemplate.opsForValue().set(sourceKey(movieId), masterPlaylistKey, properties.getCacheTtl());
    }

    @Override
    public Optional<String> getMasterManifest(UUID movieId) {
        return Optional.ofNullable(redisTemplate.opsForValue().get(masterManifestKey(movieId)));
    }

    @Override
    public void cacheMasterManifest(UUID movieId, String manifest) {
        cacheIndexedValue(movieId, masterManifestKey(movieId), manifest);
    }

    @Override
    public Optional<String> getVariantManifest(UUID movieId, String variantName) {
        return Optional.ofNullable(redisTemplate.opsForValue().get(variantManifestKey(movieId, variantName)));
    }

    @Override
    public void cacheVariantManifest(UUID movieId, String variantName, String manifest) {
        cacheIndexedValue(movieId, variantManifestKey(movieId, variantName), manifest);
    }

    @Override
    public Optional<byte[]> getSegmentBytes(UUID movieId, String variantName, String segmentFileName) {
        return Optional.ofNullable(redisTemplate.opsForValue().get(segmentKey(movieId, variantName, segmentFileName)))
                .map(encoded -> Base64.getDecoder().decode(encoded));
    }

    @Override
    public void cacheSegmentBytes(UUID movieId, String variantName, String segmentFileName, byte[] segmentBytes) {
        cacheIndexedValue(
                movieId,
                segmentKey(movieId, variantName, segmentFileName),
                Base64.getEncoder().encodeToString(segmentBytes),
                properties.getSegmentCacheTtl()
        );
    }

    @Override
    public void invalidateMovieCaches(UUID movieId) {
        String indexKey = indexKey(movieId);
        Set<String> keys = redisTemplate.opsForSet().members(indexKey);
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
        redisTemplate.delete(indexKey);
    }

    private void cacheIndexedValue(UUID movieId, String key, String value) {
        cacheIndexedValue(movieId, key, value, properties.getCacheTtl());
    }

    private void cacheIndexedValue(UUID movieId, String key, String value, java.time.Duration ttl) {
        redisTemplate.opsForValue().set(key, value, ttl);

        String indexKey = indexKey(movieId);
        redisTemplate.opsForSet().add(indexKey, key);
        redisTemplate.expire(indexKey, Math.max(properties.getCacheTtl().toMillis(), ttl.toMillis()), TimeUnit.MILLISECONDS);
    }

    private String sourceKey(UUID movieId) {
        return SOURCE_KEY_PREFIX + movieId;
    }

    private String masterManifestKey(UUID movieId) {
        return MANIFEST_MASTER_PREFIX + movieId;
    }

    private String variantManifestKey(UUID movieId, String variantName) {
        return MANIFEST_VARIANT_PREFIX + movieId + ":" + variantName;
    }

    private String indexKey(UUID movieId) {
        return INDEX_PREFIX + movieId;
    }

    private String segmentKey(UUID movieId, String variantName, String segmentFileName) {
        return SEGMENT_PREFIX + movieId + ":" + variantName + ":" + segmentFileName;
    }
}
