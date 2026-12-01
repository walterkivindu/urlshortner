package com.example.urlshortner.url;

import java.time.Instant;

public record ShortUrlResponse(String shortCode, String originalUrl, String shortUrl, Instant createdAt) {
}
