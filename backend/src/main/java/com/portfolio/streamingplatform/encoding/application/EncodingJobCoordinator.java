package com.portfolio.streamingplatform.encoding.application;

import com.portfolio.streamingplatform.shared.events.VideoUploadedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;

@Service
@RequiredArgsConstructor
@Slf4j
public class EncodingJobCoordinator {

    @Qualifier("encodingTaskExecutor")
    private final Executor encodingTaskExecutor;
    private final EncodingWorkflowService encodingWorkflowService;

    public void queue(VideoUploadedEvent event) {
        try {
            encodingTaskExecutor.execute(() -> encodingWorkflowService.handleVideoUploaded(event));
            log.info("Queued encoding job movieId={} rawVideoKey={}", event.movieId(), event.rawVideoKey());
        } catch (RejectedExecutionException ex) {
            log.warn("Encoding queue is full for movieId={} rawVideoKey={}", event.movieId(), event.rawVideoKey());
            throw ex;
        }
    }
}
