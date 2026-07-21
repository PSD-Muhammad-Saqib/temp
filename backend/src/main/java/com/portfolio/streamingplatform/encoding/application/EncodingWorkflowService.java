package com.portfolio.streamingplatform.encoding.application;

import com.portfolio.streamingplatform.content.application.ContentService;
import com.portfolio.streamingplatform.content.application.EncodingCompletionResult;
import com.portfolio.streamingplatform.content.application.EncodingFailureResult;
import com.portfolio.streamingplatform.content.application.EncodingStartResult;
import com.portfolio.streamingplatform.encoding.application.model.EncodingWorkspace;
import com.portfolio.streamingplatform.encoding.application.port.out.EncodingStorage;
import com.portfolio.streamingplatform.encoding.application.port.out.EncodingWorkspaceManager;
import com.portfolio.streamingplatform.encoding.application.port.out.VideoTranscoder;
import com.portfolio.streamingplatform.shared.events.MovieRenditionReadyEvent;
import com.portfolio.streamingplatform.shared.events.VideoUploadedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class EncodingWorkflowService {

    private final ContentService contentService;
    private final EncodingStorage encodingStorage;
    private final EncodingWorkspaceManager workspaceManager;
    private final VideoTranscoder videoTranscoder;
    private final ApplicationEventPublisher applicationEventPublisher;

    public void handleVideoUploaded(VideoUploadedEvent event) {
        EncodingStartResult startResult = contentService.beginEncoding(event.movieId(), event.rawVideoKey());
        if (startResult != EncodingStartResult.STARTED) {
            log.info(
                    "Skipping encoding for movieId={} rawVideoKey={} reason={}",
                    event.movieId(),
                    event.rawVideoKey(),
                    startResult
            );
            return;
        }

        EncodingWorkspace workspace = null;
        try {
            workspace = workspaceManager.create(event.movieId());
            encodingStorage.downloadRawVideo(event.rawVideoKey(), workspace.inputVideoPath());
            videoTranscoder.transcodeToHls(
                    workspace.inputVideoPath(),
                    workspace.hlsOutputDirectory(),
                    rendition -> {
                        applicationEventPublisher.publishEvent(new MovieRenditionReadyEvent(event.movieId(), rendition));
                        log.info("Completed rendition movieId={} rendition={}", event.movieId(), rendition);
                    }
            );
            String hlsMasterPlaylistKey = encodingStorage.uploadEncodedVideo(event.movieId(), workspace.hlsOutputDirectory());

            EncodingCompletionResult completionResult = contentService.completeEncoding(
                    event.movieId(),
                    event.rawVideoKey(),
                    hlsMasterPlaylistKey
            );

            if (completionResult == EncodingCompletionResult.IGNORED_STALE_UPLOAD) {
                log.info(
                        "Ignoring completion for stale upload movieId={} rawVideoKey={} after encoded output was generated",
                        event.movieId(),
                        event.rawVideoKey()
                );
                return;
            }

            log.info(
                    "Completed encoding for movieId={} rawVideoKey={} masterPlaylistKey={}",
                    event.movieId(),
                    event.rawVideoKey(),
                    hlsMasterPlaylistKey
            );
        } catch (RuntimeException ex) {
            markFailure(event, ex);
            throw ex;
        } finally {
            workspaceManager.cleanup(workspace);
        }
    }

    private void markFailure(VideoUploadedEvent event, RuntimeException ex) {
        String failureReason = abbreviateFailureReason(ex);
        EncodingFailureResult failureResult = contentService.failEncoding(
                event.movieId(),
                event.rawVideoKey(),
                failureReason
        );

        if (failureResult == EncodingFailureResult.IGNORED_STALE_UPLOAD) {
            log.info(
                    "Ignoring encoding failure update for stale upload movieId={} rawVideoKey={}",
                    event.movieId(),
                    event.rawVideoKey()
            );
            return;
        }

        log.error(
                "Encoding failed for movieId={} rawVideoKey={} reason={}",
                event.movieId(),
                event.rawVideoKey(),
                failureReason,
                ex
        );
    }

    private String abbreviateFailureReason(RuntimeException ex) {
        String message = ex.getMessage();
        if (message == null || message.isBlank()) {
            return "Encoding failed";
        }
        return message.length() <= 1000 ? message : message.substring(0, 1000);
    }
}
