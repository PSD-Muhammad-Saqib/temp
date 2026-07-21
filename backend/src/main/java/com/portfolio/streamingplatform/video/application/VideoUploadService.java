package com.portfolio.streamingplatform.video.application;

import com.portfolio.streamingplatform.content.application.ContentService;
import com.portfolio.streamingplatform.content.domain.VideoStatus;
import com.portfolio.streamingplatform.video.api.response.VideoUploadResponse;
import com.portfolio.streamingplatform.video.application.command.UploadVideoCommand;
import com.portfolio.streamingplatform.video.application.exception.InvalidVideoUploadException;
import com.portfolio.streamingplatform.video.application.port.out.RawVideoStorage;
import com.portfolio.streamingplatform.video.application.port.out.StoredVideoObject;
import com.portfolio.streamingplatform.video.application.port.out.VideoUploadEventPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;

@Service
@Slf4j
@RequiredArgsConstructor
public class VideoUploadService {

    private final ContentService contentService;
    private final RawVideoStorage rawVideoStorage;
    private final VideoUploadEventPublisher videoUploadEventPublisher;

    @Transactional
    public VideoUploadResponse upload(UploadVideoCommand command) {
        validate(command);
        contentService.assertMovieExists(command.movieId());

        InputStream inputStream = command.inputStream();
        try (inputStream) {
            StoredVideoObject storedVideo = rawVideoStorage.store(command);

            try {
                contentService.markMovieQueued(command.movieId(), storedVideo.objectKey());
                videoUploadEventPublisher.publish(command.movieId(), storedVideo.objectKey());

                log.info("Uploaded raw video for movieId={} key={}", command.movieId(), storedVideo.objectKey());
                return new VideoUploadResponse(command.movieId(), storedVideo.objectKey(), VideoStatus.QUEUED);
            } catch (RuntimeException ex) {
                cleanupUploadedObject(storedVideo.objectKey(), command.movieId(), ex);
                throw ex;
            }
        } catch (IOException ex) {
            throw new InvalidVideoUploadException("Failed to read uploaded video stream");
        }
    }

    private void validate(UploadVideoCommand command) {
        if (command.contentLength() <= 0) {
            throw new InvalidVideoUploadException("Video file must not be empty");
        }
        if (command.originalFilename() == null || command.originalFilename().isBlank()) {
            throw new InvalidVideoUploadException("Original filename is required");
        }
        if (command.inputStream() == null) {
            throw new InvalidVideoUploadException("Video input stream is required");
        }
    }

    private void cleanupUploadedObject(String objectKey, java.util.UUID movieId, RuntimeException cause) {
        try {
            rawVideoStorage.delete(objectKey);
            log.warn("Rolled back uploaded object for movieId={} key={} after downstream failure", movieId, objectKey, cause);
        } catch (RuntimeException cleanupFailure) {
            log.error("Failed to clean up uploaded object for movieId={} key={}", movieId, objectKey, cleanupFailure);
        }
    }
}
