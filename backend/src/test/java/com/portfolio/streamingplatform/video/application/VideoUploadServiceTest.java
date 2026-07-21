package com.portfolio.streamingplatform.video.application;

import com.portfolio.streamingplatform.content.application.ContentService;
import com.portfolio.streamingplatform.content.domain.VideoStatus;
import com.portfolio.streamingplatform.video.api.response.VideoUploadResponse;
import com.portfolio.streamingplatform.video.application.command.UploadVideoCommand;
import com.portfolio.streamingplatform.video.application.exception.InvalidVideoUploadException;
import com.portfolio.streamingplatform.video.application.port.out.RawVideoStorage;
import com.portfolio.streamingplatform.video.application.port.out.StoredVideoObject;
import com.portfolio.streamingplatform.video.application.port.out.VideoUploadEventPublisher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VideoUploadServiceTest {

    @Mock
    private ContentService contentService;

    @Mock
    private RawVideoStorage rawVideoStorage;

    @Mock
    private VideoUploadEventPublisher videoUploadEventPublisher;

    @InjectMocks
    private VideoUploadService videoUploadService;

    @Test
    void uploadShouldStoreVideoUpdateContentAndPublishEvent() {
        UUID movieId = UUID.randomUUID();
        UploadVideoCommand command = validCommand(movieId);

        when(rawVideoStorage.store(command)).thenReturn(new StoredVideoObject("raw/" + movieId + "/sample.mp4"));

        VideoUploadResponse response = videoUploadService.upload(command);

        verify(contentService).assertMovieExists(movieId);
        verify(contentService).markMovieUploaded(movieId, "raw/" + movieId + "/sample.mp4");
        verify(videoUploadEventPublisher).publish(movieId, "raw/" + movieId + "/sample.mp4");
        assertThat(response.status()).isEqualTo(VideoStatus.UPLOADED);
    }

    @Test
    void uploadShouldRejectEmptyFile() {
        UUID movieId = UUID.randomUUID();
        UploadVideoCommand command = new UploadVideoCommand(
                movieId,
                "empty.mp4",
                "video/mp4",
                0,
                new ByteArrayInputStream(new byte[0])
        );

        assertThatThrownBy(() -> videoUploadService.upload(command))
                .isInstanceOf(InvalidVideoUploadException.class)
                .hasMessageContaining("must not be empty");

        verify(rawVideoStorage, never()).store(command);
        verify(videoUploadEventPublisher, never()).publish(movieId, "raw/" + movieId + "/empty.mp4");
    }

    @Test
    void uploadShouldDeleteObjectWhenContentUpdateFails() {
        UUID movieId = UUID.randomUUID();
        UploadVideoCommand command = validCommand(movieId);

        when(rawVideoStorage.store(command)).thenReturn(new StoredVideoObject("raw/" + movieId + "/sample.mp4"));
        org.mockito.Mockito.doThrow(new IllegalStateException("db failure"))
                .when(contentService)
                .markMovieUploaded(movieId, "raw/" + movieId + "/sample.mp4");

        assertThatThrownBy(() -> videoUploadService.upload(command))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("db failure");

        verify(rawVideoStorage).delete("raw/" + movieId + "/sample.mp4");
        verify(videoUploadEventPublisher, never()).publish(movieId, "raw/" + movieId + "/sample.mp4");
    }

    private UploadVideoCommand validCommand(UUID movieId) {
        byte[] bytes = "video-bytes".getBytes(StandardCharsets.UTF_8);
        return new UploadVideoCommand(
                movieId,
                "sample.mp4",
                "video/mp4",
                bytes.length,
                new ByteArrayInputStream(bytes)
        );
    }
}
