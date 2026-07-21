package com.portfolio.streamingplatform.video.infrastructure.storage.s3;

import com.portfolio.streamingplatform.video.application.command.UploadVideoCommand;
import com.portfolio.streamingplatform.video.application.exception.VideoUploadException;
import com.portfolio.streamingplatform.video.application.port.out.RawVideoStorage;
import com.portfolio.streamingplatform.video.application.port.out.StoredVideoObject;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.util.Locale;
import java.util.UUID;

@Component
@Slf4j
@RequiredArgsConstructor
public class S3RawVideoStorage implements RawVideoStorage {

    private final S3Client s3Client;
    private final S3StorageProperties properties;

    @Override
    public StoredVideoObject store(UploadVideoCommand command) {
        String objectKey = buildObjectKey(command.movieId(), command.originalFilename());

        try {
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(properties.getBucket())
                    .key(objectKey)
                    .contentType(resolveContentType(command.contentType()))
                    .build();

            s3Client.putObject(
                    putObjectRequest,
                    RequestBody.fromInputStream(command.inputStream(), command.contentLength())
            );

            log.info("Stored raw video in S3 bucket={} key={} movieId={}", properties.getBucket(), objectKey, command.movieId());
            return new StoredVideoObject(objectKey);
        } catch (S3Exception | SdkClientException ex) {
            throw new VideoUploadException("Failed to upload raw video to object storage", ex);
        }
    }

    @Override
    public void delete(String objectKey) {
        try {
            s3Client.deleteObject(DeleteObjectRequest.builder()
                    .bucket(properties.getBucket())
                    .key(objectKey)
                    .build());
        } catch (S3Exception | SdkClientException ex) {
            throw new VideoUploadException("Failed to clean up uploaded object from storage", ex);
        }
    }

    private String buildObjectKey(UUID movieId, String originalFilename) {
        String sanitizedFilename = originalFilename
                .trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9._-]", "-");
        return "%s/%s/%s".formatted(properties.getRawVideosPrefix(), movieId, sanitizedFilename);
    }

    private String resolveContentType(String contentType) {
        return contentType == null || contentType.isBlank()
                ? "application/octet-stream"
                : contentType;
    }
}
