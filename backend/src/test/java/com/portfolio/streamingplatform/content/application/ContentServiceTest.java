package com.portfolio.streamingplatform.content.application;

import com.portfolio.streamingplatform.content.api.request.CreateMovieRequest;
import com.portfolio.streamingplatform.content.api.request.UpdateMovieRequest;
import com.portfolio.streamingplatform.content.api.response.MovieResponse;
import com.portfolio.streamingplatform.content.application.exception.MovieNotFoundException;
import com.portfolio.streamingplatform.content.domain.Movie;
import com.portfolio.streamingplatform.content.domain.VideoStatus;
import com.portfolio.streamingplatform.content.infrastructure.persistence.MovieRepository;
import com.portfolio.streamingplatform.shared.events.VideoEncodedEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ContentServiceTest {

    @Mock
    private MovieRepository movieRepository;

    @Mock
    private ApplicationEventPublisher applicationEventPublisher;

    @InjectMocks
    private ContentService contentService;

    @Test
    void createMovieShouldDefaultStatusToPending() {
        CreateMovieRequest request = new CreateMovieRequest("Inception", "Sci-Fi", "Dream heist");

        when(movieRepository.save(any(Movie.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MovieResponse response = contentService.createMovie(request);

        assertThat(response.status()).isEqualTo(VideoStatus.PENDING);
        assertThat(response.title()).isEqualTo("Inception");

        ArgumentCaptor<Movie> captor = ArgumentCaptor.forClass(Movie.class);
        verify(movieRepository).save(captor.capture());
        assertThat(captor.getValue().getId()).isNotNull();
    }

    @Test
    void getMovieShouldThrowWhenMovieDoesNotExist() {
        UUID movieId = UUID.randomUUID();
        when(movieRepository.findById(movieId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> contentService.getMovie(movieId))
                .isInstanceOf(MovieNotFoundException.class)
                .hasMessageContaining(movieId.toString());
    }

    @Test
    void searchMoviesShouldMapRepositoryResults() {
        Movie movie = Movie.create("Interstellar", "Sci-Fi", "Space travel");
        when(movieRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of(movie));

        List<MovieResponse> results = contentService.searchMovies("stellar", "Sci-Fi", VideoStatus.PENDING);

        assertThat(results).hasSize(1);
        assertThat(results.getFirst().title()).isEqualTo("Interstellar");
    }

    @Test
    void updateMovieShouldChangeMetadata() {
        UUID movieId = UUID.randomUUID();
        Movie movie = Movie.create("Old Title", "Drama", "Old description");

        when(movieRepository.findById(movieId)).thenReturn(Optional.of(movie));

        MovieResponse updated = contentService.updateMovie(
                movieId,
                new UpdateMovieRequest("New Title", "Thriller", "New description")
        );

        assertThat(updated.title()).isEqualTo("New Title");
        assertThat(updated.genre()).isEqualTo("Thriller");
        assertThat(updated.description()).isEqualTo("New description");
    }

    @Test
    void completeEncodingShouldPublishEncodedEvent() {
        UUID movieId = UUID.randomUUID();
        Movie movie = Movie.create("Interstellar", "Sci-Fi", "Space travel");
        movie.markUploaded("raw/" + movieId + "/video.mp4");

        when(movieRepository.findById(movieId)).thenReturn(Optional.of(movie));

        EncodingCompletionResult result = contentService.completeEncoding(
                movieId,
                "raw/" + movieId + "/video.mp4",
                "hls/" + movieId + "/master.m3u8"
        );

        assertThat(result).isEqualTo(EncodingCompletionResult.COMPLETED);
        verify(applicationEventPublisher).publishEvent(new VideoEncodedEvent(movieId, "hls/" + movieId + "/master.m3u8"));
    }
}
