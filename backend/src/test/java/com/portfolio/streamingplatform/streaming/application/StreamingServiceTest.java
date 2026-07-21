package com.portfolio.streamingplatform.streaming.application;

import com.portfolio.streamingplatform.content.application.ContentService;
import com.portfolio.streamingplatform.content.application.MovieStreamSource;
import com.portfolio.streamingplatform.content.domain.VideoStatus;
import com.portfolio.streamingplatform.streaming.application.port.out.StreamingCacheRepository;
import com.portfolio.streamingplatform.streaming.application.port.out.StreamingPlaylistStorage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StreamingServiceTest {

    @Mock
    private ContentService contentService;

    @Mock
    private StreamingCacheRepository cacheRepository;

    @Mock
    private StreamingPlaylistStorage playlistStorage;

    @Test
    void shouldRewriteMasterPlaylistToBackendVariantEndpoints() {
        UUID movieId = UUID.randomUUID();
        String masterKey = "hls/" + movieId + "/master.m3u8";
        String masterPlaylist = """
                #EXTM3U
                #EXT-X-STREAM-INF:BANDWIDTH=5000000,RESOLUTION=1920x1080
                1080p/playlist.m3u8
                """;

        StreamingService streamingService = streamingService();
        when(cacheRepository.getMasterManifest(movieId)).thenReturn(Optional.empty());
        when(cacheRepository.getMasterPlaylistKey(movieId)).thenReturn(Optional.of(masterKey));
        when(playlistStorage.readTextObject(masterKey)).thenReturn(masterPlaylist);

        String rewritten = streamingService.getMasterPlaylist(movieId);

        assertThat(rewritten).contains("/api/v1/streams/" + movieId + "/variants/1080p.m3u8");
        verify(cacheRepository).cacheMasterManifest(movieId, rewritten);
    }

    @Test
    void shouldRewriteVariantPlaylistToPresignedSegmentUrls() {
        UUID movieId = UUID.randomUUID();
        String masterKey = "hls/" + movieId + "/master.m3u8";
        String variantKey = "hls/" + movieId + "/720p/playlist.m3u8";
        String variantPlaylist = """
                #EXTM3U
                #EXTINF:10.0,
                segment_000.ts
                """;

        StreamingService streamingService = streamingService();
        when(cacheRepository.getVariantManifest(movieId, "720p")).thenReturn(Optional.empty());
        when(cacheRepository.getMasterPlaylistKey(movieId)).thenReturn(Optional.of(masterKey));
        when(playlistStorage.readTextObject(variantKey)).thenReturn(variantPlaylist);
        when(playlistStorage.presignGetObject("hls/" + movieId + "/720p/segment_000.ts", Duration.ofMinutes(60)))
                .thenReturn("https://signed.example/segment_000.ts");

        String rewritten = streamingService.getVariantPlaylist(movieId, "720p");

        assertThat(rewritten).contains("https://signed.example/segment_000.ts");
        verify(cacheRepository).cacheVariantManifest(movieId, "720p", rewritten);
    }

    @Test
    void shouldFallbackToDatabaseWhenMasterKeyIsNotCached() {
        UUID movieId = UUID.randomUUID();
        String masterKey = "hls/" + movieId + "/master.m3u8";

        StreamingService streamingService = streamingService();
        when(cacheRepository.getMasterManifest(movieId)).thenReturn(Optional.empty());
        when(cacheRepository.getMasterPlaylistKey(movieId)).thenReturn(Optional.empty());
        when(contentService.getMovieStreamSource(movieId)).thenReturn(new MovieStreamSource(movieId, VideoStatus.READY, masterKey));
        when(playlistStorage.readTextObject(masterKey)).thenReturn("#EXTM3U\n");

        streamingService.getMasterPlaylist(movieId);

        verify(cacheRepository).cacheMasterPlaylistKey(movieId, masterKey);
    }

    @Test
    void shouldRegisterEncodedVideoByUpdatingKeyAndInvalidatingManifests() {
        UUID movieId = UUID.randomUUID();
        String masterKey = "hls/" + movieId + "/master.m3u8";

        StreamingService streamingService = streamingService();
        streamingService.registerEncodedVideo(movieId, masterKey);

        verify(cacheRepository).cacheMasterPlaylistKey(movieId, masterKey);
        verify(cacheRepository).invalidateMovieCaches(movieId);
        verify(contentService, never()).getMovieStreamSource(movieId);
    }

    private StreamingProperties properties() {
        StreamingProperties properties = new StreamingProperties();
        properties.setCacheTtl(Duration.ofMinutes(55));
        properties.setPresignedUrlTtl(Duration.ofMinutes(60));
        return properties;
    }

    private StreamingService streamingService() {
        return new StreamingService(contentService, cacheRepository, playlistStorage, properties());
    }
}
