package com.portfolio.streamingplatform.encoding.infrastructure.ffmpeg;

import com.portfolio.streamingplatform.encoding.application.exception.EncodingException;
import com.portfolio.streamingplatform.encoding.application.port.out.VideoTranscoder;
import com.portfolio.streamingplatform.encoding.infrastructure.filesystem.EncodingProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

@Component
@Slf4j
@RequiredArgsConstructor
public class FfmpegVideoTranscoder implements VideoTranscoder {

    private static final List<HlsRendition> RENDITIONS = List.of(
            new HlsRendition("1080p", 1080, "5000k", "5350k", "7500k", 1920, 1080, 5000000),
            new HlsRendition("720p", 720, "2800k", "2996k", "4200k", 1280, 720, 2800000),
            new HlsRendition("480p", 480, "1200k", "1284k", "1800k", 854, 480, 1200000),
            new HlsRendition("360p", 360, "800k", "856k", "1200k", 640, 360, 800000)
    );

    private final EncodingProperties properties;

    @Override
    public void transcodeToHls(Path inputVideoPath, Path outputDirectory, Consumer<String> onRenditionReady) {
        try {
            Files.createDirectories(outputDirectory);
        } catch (IOException ex) {
            throw new EncodingException("Failed to prepare HLS output directory", ex);
        }

        for (HlsRendition rendition : RENDITIONS) {
            runRendition(inputVideoPath, outputDirectory, rendition);
            onRenditionReady.accept(rendition.name());
        }

        writeMasterPlaylist(outputDirectory);
    }

    private void runRendition(Path inputVideoPath, Path outputDirectory, HlsRendition rendition) {
        Path renditionDirectory = outputDirectory.resolve(rendition.name());
        Path playlistPath = renditionDirectory.resolve("playlist.m3u8");
        Path segmentPattern = renditionDirectory.resolve("segment_%03d.ts");

        try {
            Files.createDirectories(renditionDirectory);
        } catch (IOException ex) {
            throw new EncodingException("Failed to prepare rendition directory for " + rendition.name(), ex);
        }

        List<String> command = new ArrayList<>();
        command.add(properties.getBinaryPath());
        command.add("-y");
        command.add("-i");
        command.add(inputVideoPath.toString());
        command.add("-vf");
        command.add("scale=-2:" + rendition.scaleHeight());
        command.add("-c:a");
        command.add("aac");
        command.add("-ar");
        command.add("48000");
        command.add("-b:a");
        command.add("128k");
        command.add("-c:v");
        command.add("h264");
        command.add("-preset");
        command.add("veryfast");
        command.add("-profile:v");
        command.add("main");
        command.add("-crf");
        command.add("20");
        command.add("-sc_threshold");
        command.add("0");
        command.add("-g");
        command.add("48");
        command.add("-keyint_min");
        command.add("48");
        command.add("-b:v");
        command.add(rendition.videoBitrate());
        command.add("-maxrate");
        command.add(rendition.maxRate());
        command.add("-bufsize");
        command.add(rendition.bufferSize());
        command.add("-hls_time");
        command.add(String.valueOf(properties.getSegmentDurationSeconds()));
        command.add("-hls_playlist_type");
        command.add("vod");
        command.add("-hls_segment_filename");
        command.add(segmentPattern.toString());
        command.add("-f");
        command.add("hls");
        command.add(playlistPath.toString());

        runFfmpeg(command, rendition.name());
    }

    private void runFfmpeg(List<String> command, String renditionName) {
        log.info("Starting FFmpeg rendition={} binaryPath={} input={}",
                renditionName,
                properties.getBinaryPath(),
                command.size() > 3 ? command.get(3) : "unknown");

        ProcessBuilder processBuilder = new ProcessBuilder(command);
        processBuilder.redirectErrorStream(true);

        try {
            Process process = processBuilder.start();
            String output = readProcessOutput(process);
            int exitCode = process.waitFor();
            if (exitCode != 0) {
                throw new EncodingException(
                        "FFmpeg failed for rendition %s with exit code %d. Output: %s"
                                .formatted(renditionName, exitCode, output)
                );
            }
        } catch (IOException ex) {
            throw new EncodingException(
                    "Failed to start FFmpeg for rendition " + renditionName
                            + " using binary path '" + properties.getBinaryPath() + "'",
                    ex
            );
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new EncodingException("FFmpeg execution interrupted for rendition " + renditionName, ex);
        }
    }

    private String readProcessOutput(Process process) throws IOException {
        StringBuilder output = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8)
        )) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (output.length() > 0) {
                    output.append(System.lineSeparator());
                }
                output.append(line);
            }
        }
        return output.toString();
    }

    private void writeMasterPlaylist(Path outputDirectory) {
        StringBuilder masterPlaylist = new StringBuilder()
                .append("#EXTM3U").append(System.lineSeparator())
                .append("#EXT-X-VERSION:3").append(System.lineSeparator())
                .append("#EXT-X-INDEPENDENT-SEGMENTS").append(System.lineSeparator());

        for (HlsRendition rendition : RENDITIONS) {
            masterPlaylist.append("#EXT-X-STREAM-INF:BANDWIDTH=")
                    .append(rendition.bandwidth())
                    .append(",RESOLUTION=")
                    .append(rendition.width())
                    .append("x")
                    .append(rendition.height())
                    .append(System.lineSeparator())
                    .append(rendition.name())
                    .append("/playlist.m3u8")
                    .append(System.lineSeparator());
        }

        try {
            Files.writeString(outputDirectory.resolve("master.m3u8"), masterPlaylist.toString(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new EncodingException("Failed to write HLS master playlist", ex);
        }
    }

    private record HlsRendition(
            String name,
            int scaleHeight,
            String videoBitrate,
            String maxRate,
            String bufferSize,
            int width,
            int height,
            int bandwidth
    ) {
    }
}
