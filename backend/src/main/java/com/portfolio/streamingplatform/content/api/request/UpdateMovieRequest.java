package com.portfolio.streamingplatform.content.api.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateMovieRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 100) String genre,
        @NotBlank @Size(max = 4000) String description
) {
}
