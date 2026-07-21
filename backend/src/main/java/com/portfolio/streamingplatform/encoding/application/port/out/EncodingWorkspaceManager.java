package com.portfolio.streamingplatform.encoding.application.port.out;

import com.portfolio.streamingplatform.encoding.application.model.EncodingWorkspace;

import java.util.UUID;

public interface EncodingWorkspaceManager {

    EncodingWorkspace create(UUID movieId);

    void cleanup(EncodingWorkspace workspace);
}
