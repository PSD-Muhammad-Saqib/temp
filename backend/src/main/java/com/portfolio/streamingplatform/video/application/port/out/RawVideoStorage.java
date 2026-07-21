package com.portfolio.streamingplatform.video.application.port.out;

import com.portfolio.streamingplatform.video.application.command.UploadVideoCommand;

public interface RawVideoStorage {

    StoredVideoObject store(UploadVideoCommand command);

    void delete(String objectKey);
}
