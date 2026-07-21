package com.portfolio.streamingplatform.video.api;

import com.portfolio.streamingplatform.video.api.response.VideoUploadResponse;
import com.portfolio.streamingplatform.video.application.VideoUploadService;
import com.portfolio.streamingplatform.video.application.command.UploadVideoCommand;
import com.portfolio.streamingplatform.video.application.exception.InvalidVideoUploadException;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/movies/{movieId}/video")
@RequiredArgsConstructor
@Slf4j
public class VideoUploadController {

    private final VideoUploadService videoUploadService;

    @PostMapping(consumes = "multipart/form-data")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public VideoUploadResponse upload(
            @PathVariable UUID movieId,
            @NotNull @RequestPart("file") MultipartFile file
    ) {
        log.info(
                "Video upload request received movieId={} filename={} contentType={} size={}",
                movieId,
                file.getOriginalFilename(),
                file.getContentType(),
                file.getSize()
        );
        try {
            UploadVideoCommand command = new UploadVideoCommand(
                    movieId,
                    file.getOriginalFilename(),
                    file.getContentType(),
                    file.getSize(),
                    file.getInputStream()
            );
            return videoUploadService.upload(command);
        } catch (IOException ex) {
            throw new InvalidVideoUploadException("Failed to access uploaded file");
        }
    }
}
