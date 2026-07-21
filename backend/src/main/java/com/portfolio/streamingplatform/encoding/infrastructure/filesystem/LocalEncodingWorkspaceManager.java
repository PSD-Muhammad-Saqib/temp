package com.portfolio.streamingplatform.encoding.infrastructure.filesystem;

import com.portfolio.streamingplatform.encoding.application.exception.EncodingException;
import com.portfolio.streamingplatform.encoding.application.model.EncodingWorkspace;
import com.portfolio.streamingplatform.encoding.application.port.out.EncodingWorkspaceManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.UUID;
import java.util.stream.Stream;

@Component
@Slf4j
@RequiredArgsConstructor
public class LocalEncodingWorkspaceManager implements EncodingWorkspaceManager {

    private final EncodingProperties properties;

    @Override
    public EncodingWorkspace create(UUID movieId) {
        try {
            Path workingRoot = Path.of(properties.getWorkingRoot());
            Files.createDirectories(workingRoot);
            Path root = Files.createTempDirectory(workingRoot, movieId + "-");
            Path input = root.resolve("input.mp4");
            Path output = root.resolve("hls");
            Files.createDirectories(output);
            return new EncodingWorkspace(root, input, output);
        } catch (IOException ex) {
            throw new EncodingException("Failed to create encoding workspace", ex);
        }
    }

    @Override
    public void cleanup(EncodingWorkspace workspace) {
        if (workspace == null) {
            return;
        }

        Path root = workspace.rootDirectory();
        if (root == null || Files.notExists(root)) {
            return;
        }

        try (Stream<Path> paths = Files.walk(root)) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ex) {
                    log.warn("Failed to delete workspace path={}", path, ex);
                }
            });
        } catch (IOException ex) {
            log.warn("Failed to walk workspace root={}", root, ex);
        }
    }
}
