package com.example.urlshortner.url;

import jakarta.validation.constraints.NotBlank;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Request to create a shortened URL")
public record CreateShortUrlRequest(
        @NotBlank
        @Schema(description = "Absolute HTTP or HTTPS URL", format = "uri", example = "https://example.com/articles/getting-started")
        String url) {
}
