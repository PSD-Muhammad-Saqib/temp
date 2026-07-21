package com.portfolio.streamingplatform.encoding.application.model;

import java.nio.file.Path;

public record EncodingWorkspace(
        Path rootDirectory,
        Path inputVideoPath,
        Path hlsOutputDirectory
) {
}
