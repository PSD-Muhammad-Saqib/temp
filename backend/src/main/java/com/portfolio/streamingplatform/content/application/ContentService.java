package com.portfolio.streamingplatform.content.application;

import com.portfolio.streamingplatform.content.api.request.CreateMovieRequest;
import com.portfolio.streamingplatform.content.api.request.UpdateMovieRequest;
import com.portfolio.streamingplatform.content.api.response.MovieResponse;
import com.portfolio.streamingplatform.content.application.exception.MovieNotFoundException;
import com.portfolio.streamingplatform.content.domain.Movie;
import com.portfolio.streamingplatform.content.domain.VideoStatus;
import com.portfolio.streamingplatform.content.infrastructure.persistence.MovieRepository;
import com.portfolio.streamingplatform.content.infrastructure.persistence.MovieSpecifications;
import com.portfolio.streamingplatform.shared.events.VideoEncodedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class ContentService {

    private final MovieRepository movieRepository;
    private final ApplicationEventPublisher applicationEventPublisher;
    private final MovieLifecycleEventPublisher movieLifecycleEventPublisher;

    public MovieResponse createMovie(CreateMovieRequest request) {
        Movie movie = Movie.create(request.title(), request.genre(), request.description());
        Movie savedMovie = movieRepository.save(movie);
        movieLifecycleEventPublisher.publish("CREATED", savedMovie);
        log.info("Created movie movieId={} title={} status={}", savedMovie.getId(), savedMovie.getTitle(), savedMovie.getStatus());
        return MovieResponse.from(savedMovie);
    }

    public void assertMovieExists(UUID movieId) {
        if (!movieRepository.existsById(movieId)) {
            throw new MovieNotFoundException(movieId);
        }
    }

    @Transactional(readOnly = true)
    public MovieResponse getMovie(UUID movieId) {
        return movieRepository.findById(movieId)
                .map(MovieResponse::from)
                .orElseThrow(() -> new MovieNotFoundException(movieId));
    }

    @Transactional(readOnly = true)
    public MovieStreamSource getMovieStreamSource(UUID movieId) {
        return movieRepository.findById(movieId)
                .map(movie -> new MovieStreamSource(
                        movie.getId(),
                        movie.getStatus(),
                        movie.getHlsMasterPlaylistKey()
                ))
                .orElseThrow(() -> new MovieNotFoundException(movieId));
    }

    @Transactional(readOnly = true)
    public List<MovieResponse> searchMovies(String title, String genre, VideoStatus status) {
        return movieRepository.findAll(
                        MovieSpecifications.withFilters(title, genre, status),
                        Sort.by(Sort.Direction.DESC, "createdAt")
                ).stream()
                .map(MovieResponse::from)
                .toList();
    }

    public MovieResponse updateMovie(UUID movieId, UpdateMovieRequest request) {
        Movie movie = movieRepository.findById(movieId)
                .orElseThrow(() -> new MovieNotFoundException(movieId));
        movie.updateMetadata(request.title(), request.genre(), request.description());
        movieLifecycleEventPublisher.publish("UPDATED", movie);
        log.info("Updated movie metadata movieId={} title={} genre={}", movieId, movie.getTitle(), movie.getGenre());
        return MovieResponse.from(movie);
    }

    public void markMovieQueued(UUID movieId, String rawVideoKey) {
        Movie movie = movieRepository.findById(movieId)
                .orElseThrow(() -> new MovieNotFoundException(movieId));
        movie.markQueued(rawVideoKey);
        movieLifecycleEventPublisher.publish("QUEUED", movie);
        log.info("Marked movie as queued movieId={} rawVideoKey={}", movieId, rawVideoKey);
    }

    public EncodingStartResult beginEncoding(UUID movieId, String expectedRawVideoKey) {
        Movie movie = movieRepository.findById(movieId)
                .orElseThrow(() -> new MovieNotFoundException(movieId));

        if (!Objects.equals(movie.getRawVideoKey(), expectedRawVideoKey)) {
            log.warn("Ignoring stale encoding start movieId={} expectedRawVideoKey={} actualRawVideoKey={}", movieId, expectedRawVideoKey, movie.getRawVideoKey());
            return EncodingStartResult.IGNORED_STALE_UPLOAD;
        }
        if (movie.getStatus() == VideoStatus.READY && movie.getHlsMasterPlaylistKey() != null) {
            log.info("Ignoring encoding start for ready movie movieId={}", movieId);
            return EncodingStartResult.IGNORED_ALREADY_READY;
        }
        if (movie.getStatus() == VideoStatus.ENCODING) {
            log.info("Ignoring duplicate encoding start for movieId={}", movieId);
            return EncodingStartResult.IGNORED_ALREADY_ENCODING;
        }
        if (movie.getStatus() != VideoStatus.QUEUED && movie.getStatus() != VideoStatus.UPLOADED && movie.getStatus() != VideoStatus.FAILED) {
            log.info("Ignoring encoding start for movieId={} because status={}", movieId, movie.getStatus());
            return EncodingStartResult.IGNORED_ALREADY_ENCODING;
        }

        movie.markEncoding();
        movieLifecycleEventPublisher.publish("ENCODING", movie);
        log.info("Marked movie as encoding movieId={} rawVideoKey={}", movieId, expectedRawVideoKey);
        return EncodingStartResult.STARTED;
    }

    public EncodingCompletionResult completeEncoding(UUID movieId, String expectedRawVideoKey, String hlsMasterPlaylistKey) {
        Movie movie = movieRepository.findById(movieId)
                .orElseThrow(() -> new MovieNotFoundException(movieId));

        if (!Objects.equals(movie.getRawVideoKey(), expectedRawVideoKey)) {
            log.warn("Ignoring stale encoding completion movieId={} expectedRawVideoKey={} actualRawVideoKey={}", movieId, expectedRawVideoKey, movie.getRawVideoKey());
            return EncodingCompletionResult.IGNORED_STALE_UPLOAD;
        }

        movie.markReady(hlsMasterPlaylistKey);
        movieLifecycleEventPublisher.publish("READY", movie);
        applicationEventPublisher.publishEvent(new VideoEncodedEvent(movieId, hlsMasterPlaylistKey));
        log.info("Marked movie as ready movieId={} hlsMasterPlaylistKey={}", movieId, hlsMasterPlaylistKey);
        return EncodingCompletionResult.COMPLETED;
    }

    public EncodingFailureResult failEncoding(UUID movieId, String expectedRawVideoKey, String failureReason) {
        Movie movie = movieRepository.findById(movieId)
                .orElseThrow(() -> new MovieNotFoundException(movieId));

        if (!Objects.equals(movie.getRawVideoKey(), expectedRawVideoKey)) {
            log.warn("Ignoring stale encoding failure movieId={} expectedRawVideoKey={} actualRawVideoKey={}", movieId, expectedRawVideoKey, movie.getRawVideoKey());
            return EncodingFailureResult.IGNORED_STALE_UPLOAD;
        }

        movie.markFailed(failureReason);
        movieLifecycleEventPublisher.publish("FAILED", movie);
        log.warn("Marked movie as failed movieId={} reason={}", movieId, failureReason);
        return EncodingFailureResult.FAILED;
    }

    public void deleteMovie(UUID movieId) {
        Movie movie = movieRepository.findById(movieId)
                .orElseThrow(() -> new MovieNotFoundException(movieId));
        movieLifecycleEventPublisher.publish("DELETED", movie);
        movieRepository.delete(movie);
        log.info("Deleted movie movieId={}", movieId);
    }
}
