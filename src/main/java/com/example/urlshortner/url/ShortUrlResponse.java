package com.example.urlshortner.url;

import java.time.Instant;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "A shortened URL mapping")
public record ShortUrlResponse(
        @Schema(description = "Seven-character, case-sensitive short code", example = "abc1234") String shortCode,
        @Schema(description = "Original destination URL", format = "uri", example = "https://example.com/articles/getting-started") String originalUrl,
        @Schema(description = "Absolute URL of the shortened link", format = "uri", example = "http://localhost:8080/abc1234") String shortUrl,
        @Schema(description = "Time at which the mapping was created", format = "date-time") Instant createdAt) {
}
