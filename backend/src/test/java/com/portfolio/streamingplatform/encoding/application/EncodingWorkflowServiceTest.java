package com.portfolio.streamingplatform.encoding.application;

import com.portfolio.streamingplatform.content.application.ContentService;
import com.portfolio.streamingplatform.content.application.EncodingCompletionResult;
import com.portfolio.streamingplatform.content.application.EncodingFailureResult;
import com.portfolio.streamingplatform.content.application.EncodingStartResult;
import com.portfolio.streamingplatform.encoding.application.model.EncodingWorkspace;
import com.portfolio.streamingplatform.encoding.application.port.out.EncodingStorage;
import com.portfolio.streamingplatform.encoding.application.port.out.EncodingWorkspaceManager;
import com.portfolio.streamingplatform.encoding.application.port.out.VideoTranscoder;
import com.portfolio.streamingplatform.shared.events.VideoUploadedEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.file.Path;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EncodingWorkflowServiceTest {

    @Mock
    private ContentService contentService;

    @Mock
    private EncodingStorage encodingStorage;

    @Mock
    private EncodingWorkspaceManager workspaceManager;

    @Mock
    private VideoTranscoder videoTranscoder;

    @InjectMocks
    private EncodingWorkflowService encodingWorkflowService;

    @Test
    void shouldRunEncodingPipelineForEligibleUpload() {
        UUID movieId = UUID.randomUUID();
        VideoUploadedEvent event = new VideoUploadedEvent(movieId, "raw/" + movieId + "/sample.mp4");
        EncodingWorkspace workspace = new EncodingWorkspace(
                Path.of("build", "encoding"),
                Path.of("build", "encoding", "input.mp4"),
                Path.of("build", "encoding", "hls")
        );

        when(contentService.beginEncoding(movieId, event.rawVideoKey())).thenReturn(EncodingStartResult.STARTED);
        when(workspaceManager.create(movieId)).thenReturn(workspace);
        when(encodingStorage.uploadEncodedVideo(movieId, workspace.hlsOutputDirectory()))
                .thenReturn("hls/" + movieId + "/master.m3u8");
        when(contentService.completeEncoding(movieId, event.rawVideoKey(), "hls/" + movieId + "/master.m3u8"))
                .thenReturn(EncodingCompletionResult.COMPLETED);

        encodingWorkflowService.handleVideoUploaded(event);

        verify(encodingStorage).downloadRawVideo(event.rawVideoKey(), workspace.inputVideoPath());
        verify(videoTranscoder).transcodeToHls(workspace.inputVideoPath(), workspace.hlsOutputDirectory());
        verify(workspaceManager).cleanup(workspace);
    }

    @Test
    void shouldSkipPipelineWhenUploadEventIsStale() {
        UUID movieId = UUID.randomUUID();
        VideoUploadedEvent event = new VideoUploadedEvent(movieId, "raw/" + movieId + "/sample.mp4");

        when(contentService.beginEncoding(movieId, event.rawVideoKey())).thenReturn(EncodingStartResult.IGNORED_STALE_UPLOAD);

        encodingWorkflowService.handleVideoUploaded(event);

        verify(workspaceManager, never()).create(movieId);
        verify(encodingStorage, never()).downloadRawVideo(anyString(), any(Path.class));
    }

    @Test
    void shouldMarkFailureAndCleanupWorkspaceWhenTranscodingFails() {
        UUID movieId = UUID.randomUUID();
        VideoUploadedEvent event = new VideoUploadedEvent(movieId, "raw/" + movieId + "/sample.mp4");
        EncodingWorkspace workspace = new EncodingWorkspace(
                Path.of("build", "encoding"),
                Path.of("build", "encoding", "input.mp4"),
                Path.of("build", "encoding", "hls")
        );

        when(contentService.beginEncoding(movieId, event.rawVideoKey())).thenReturn(EncodingStartResult.STARTED);
        when(workspaceManager.create(movieId)).thenReturn(workspace);
        org.mockito.Mockito.doThrow(new IllegalStateException("ffmpeg failed"))
                .when(videoTranscoder)
                .transcodeToHls(workspace.inputVideoPath(), workspace.hlsOutputDirectory());
        when(contentService.failEncoding(movieId, event.rawVideoKey(), "ffmpeg failed"))
                .thenReturn(EncodingFailureResult.FAILED);

        assertThatThrownBy(() -> encodingWorkflowService.handleVideoUploaded(event))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ffmpeg failed");

        verify(contentService).failEncoding(movieId, event.rawVideoKey(), "ffmpeg failed");
        verify(workspaceManager).cleanup(workspace);
    }
}
