package com.example.urlshortner.url;

import jakarta.validation.constraints.NotBlank;

public record CreateShortUrlRequest(@NotBlank String url) {
}
