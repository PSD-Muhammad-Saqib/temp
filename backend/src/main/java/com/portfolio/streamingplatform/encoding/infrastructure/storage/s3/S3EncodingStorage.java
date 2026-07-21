package com.portfolio.streamingplatform.encoding.infrastructure.storage.s3;

import com.portfolio.streamingplatform.encoding.application.exception.EncodingException;
import com.portfolio.streamingplatform.encoding.application.port.out.EncodingStorage;
import com.portfolio.streamingplatform.video.infrastructure.storage.s3.S3StorageProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.Delete;
import software.amazon.awssdk.services.s3.model.DeleteObjectsRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.ObjectIdentifier;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

@Component
@Slf4j
@RequiredArgsConstructor
public class S3EncodingStorage implements EncodingStorage {

    private final S3Client s3Client;
    private final S3StorageProperties properties;

    @Override
    public void downloadRawVideo(String rawVideoKey, Path destination) {
        try {
            Files.createDirectories(destination.getParent());
            GetObjectRequest request = GetObjectRequest.builder()
                    .bucket(properties.getBucket())
                    .key(rawVideoKey)
                    .build();

            try (ResponseInputStream<?> inputStream = s3Client.getObject(request)) {
                Files.copy(inputStream, destination);
            }
        } catch (IOException | S3Exception | SdkClientException ex) {
            throw new EncodingException("Failed to download raw video from object storage", ex);
        }
    }

    @Override
    public String uploadEncodedVideo(UUID movieId, Path hlsDirectory) {
        String prefix = encodedPrefix(movieId);
        deleteEncodedVideo(movieId);

        try (Stream<Path> paths = Files.walk(hlsDirectory)) {
            paths.filter(Files::isRegularFile)
                    .sorted(Comparator.naturalOrder())
                    .forEach(path -> uploadFile(prefix, hlsDirectory, path));
        } catch (IOException ex) {
            throw new EncodingException("Failed to walk HLS output directory", ex);
        }

        String masterKey = prefix + "/master.m3u8";
        log.info("Uploaded encoded HLS assets for movieId={} masterPlaylistKey={}", movieId, masterKey);
        return masterKey;
    }

    @Override
    public void deleteEncodedVideo(UUID movieId) {
        String prefix = encodedPrefix(movieId);

        try {
            List<ObjectIdentifier> objectsToDelete = new ArrayList<>();
            s3Client.listObjectsV2Paginator(ListObjectsV2Request.builder()
                            .bucket(properties.getBucket())
                            .prefix(prefix)
                            .build())
                    .stream()
                    .flatMap(page -> page.contents().stream())
                    .forEach(object -> objectsToDelete.add(ObjectIdentifier.builder().key(object.key()).build()));

            if (objectsToDelete.isEmpty()) {
                return;
            }

            s3Client.deleteObjects(DeleteObjectsRequest.builder()
                    .bucket(properties.getBucket())
                    .delete(Delete.builder().objects(objectsToDelete).build())
                    .build());
        } catch (S3Exception | SdkClientException ex) {
            throw new EncodingException("Failed to delete previous encoded HLS assets", ex);
        }
    }

    private void uploadFile(String prefix, Path hlsDirectory, Path file) {
        Path relativePath = hlsDirectory.relativize(file);
        String objectKey = prefix + "/" + relativePath.toString().replace('\\', '/');

        try {
            PutObjectRequest request = PutObjectRequest.builder()
                    .bucket(properties.getBucket())
                    .key(objectKey)
                    .contentType(resolveContentType(file))
                    .build();

            s3Client.putObject(request, RequestBody.fromFile(file));
        } catch (S3Exception | SdkClientException ex) {
            throw new EncodingException("Failed to upload encoded HLS asset " + objectKey, ex);
        }
    }

    private String encodedPrefix(UUID movieId) {
        return properties.getEncodedVideosPrefix() + "/" + movieId;
    }

    private String resolveContentType(Path file) {
        String filename = file.getFileName().toString().toLowerCase();
        if (filename.endsWith(".m3u8")) {
            return "application/vnd.apple.mpegurl";
        }
        if (filename.endsWith(".ts")) {
            return "video/mp2t";
        }
        return "application/octet-stream";
    }
}
