package com.portfolio.streamingplatform.streaming.application.port.out;

public interface StreamingPlaylistStorage {

    String readTextObject(String objectKey);

    byte[] readBinaryObject(String objectKey);
}
