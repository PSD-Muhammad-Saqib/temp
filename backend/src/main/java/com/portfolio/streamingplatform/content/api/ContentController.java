package com.portfolio.streamingplatform.content.api;

import com.portfolio.streamingplatform.content.application.ContentService;
import com.portfolio.streamingplatform.content.api.request.CreateMovieRequest;
import com.portfolio.streamingplatform.content.api.request.UpdateMovieRequest;
import com.portfolio.streamingplatform.content.api.response.MovieResponse;
import com.portfolio.streamingplatform.content.domain.VideoStatus;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/movies")
@RequiredArgsConstructor
@Slf4j
public class ContentController {

    private final ContentService contentService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MovieResponse createMovie(@Valid @RequestBody CreateMovieRequest request) {
        log.info("Create movie request received title={} genre={}", request.title(), request.genre());
        return contentService.createMovie(request);
    }

    @GetMapping("/{movieId}")
    public MovieResponse getMovie(@PathVariable UUID movieId) {
        log.info("Get movie request received movieId={}", movieId);
        return contentService.getMovie(movieId);
    }

    @GetMapping
    public List<MovieResponse> searchMovies(
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String genre,
            @RequestParam(required = false) VideoStatus status
    ) {
        log.info("Search movies request received title={} genre={} status={}", title, genre, status);
        return contentService.searchMovies(title, genre, status);
    }

    @PutMapping("/{movieId}")
    public MovieResponse updateMovie(@PathVariable UUID movieId, @Valid @RequestBody UpdateMovieRequest request) {
        log.info("Update movie request received movieId={} title={} genre={}", movieId, request.title(), request.genre());
        return contentService.updateMovie(movieId, request);
    }

    @DeleteMapping("/{movieId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMovie(@PathVariable UUID movieId) {
        log.info("Delete movie request received movieId={}", movieId);
        contentService.deleteMovie(movieId);
    }
}
