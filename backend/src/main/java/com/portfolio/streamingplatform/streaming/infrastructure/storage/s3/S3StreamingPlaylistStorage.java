package com.portfolio.streamingplatform.streaming.infrastructure.storage.s3;

import com.portfolio.streamingplatform.encoding.application.exception.EncodingException;
import com.portfolio.streamingplatform.streaming.application.port.out.StreamingPlaylistStorage;
import com.portfolio.streamingplatform.video.infrastructure.storage.s3.S3StorageProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.nio.charset.StandardCharsets;

@Component
@RequiredArgsConstructor
public class S3StreamingPlaylistStorage implements StreamingPlaylistStorage {

    private final S3Client s3Client;
    private final S3StorageProperties properties;

    @Override
    public String readTextObject(String objectKey) {
        return new String(readBinaryObject(objectKey), StandardCharsets.UTF_8);
    }

    @Override
    public byte[] readBinaryObject(String objectKey) {
        try {
            ResponseBytes<GetObjectResponse> response = s3Client.getObjectAsBytes(GetObjectRequest.builder()
                    .bucket(properties.getBucket())
                    .key(objectKey)
                    .build());
            return response.asByteArray();
        } catch (S3Exception | SdkClientException ex) {
            throw new EncodingException("Failed to load HLS object from storage: " + objectKey, ex);
        }
    }
}
