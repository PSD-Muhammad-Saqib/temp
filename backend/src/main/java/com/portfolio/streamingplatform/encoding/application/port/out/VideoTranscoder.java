package com.portfolio.streamingplatform.encoding.application.port.out;

import java.nio.file.Path;
import java.util.function.Consumer;

public interface VideoTranscoder {

    void transcodeToHls(Path inputVideoPath, Path outputDirectory, Consumer<String> onRenditionReady);
}
