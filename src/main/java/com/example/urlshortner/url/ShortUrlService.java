package com.example.urlshortner.url;

import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
public class ShortUrlService {

    private static final int MAX_GENERATION_ATTEMPTS = 10;

    private final ShortUrlRepository repository;
    private final ShortCodeGenerator shortCodeGenerator;
    private final Clock clock;

    @Autowired
    public ShortUrlService(ShortUrlRepository repository, ShortCodeGenerator shortCodeGenerator) {
        this(repository, shortCodeGenerator, Clock.systemUTC());
    }

    ShortUrlService(ShortUrlRepository repository, ShortCodeGenerator shortCodeGenerator, Clock clock) {
        this.repository = repository;
        this.shortCodeGenerator = shortCodeGenerator;
        this.clock = clock;
    }

    public ShortUrl create(String originalUrl) {
        String validatedUrl = validate(originalUrl);
        for (int attempt = 0; attempt < MAX_GENERATION_ATTEMPTS; attempt++) {
            String shortCode = shortCodeGenerator.generate();
            if (repository.existsByShortCode(shortCode)) {
                continue;
            }

            try {
                return repository.save(new ShortUrl(shortCode, validatedUrl, Instant.now(clock)));
            } catch (DataIntegrityViolationException exception) {
                // A concurrent request claimed this code. Generate a new one.
            }
        }
        throw new IllegalStateException("Unable to generate a unique short code");
    }

    public ShortUrl findByShortCode(String shortCode) {
        return repository.findByShortCode(shortCode)
                .orElseThrow(() -> new ShortUrlNotFoundException(shortCode));
    }

    private String validate(String originalUrl) {
        if (originalUrl == null || originalUrl.isBlank()) {
            throw new InvalidUrlException(String.valueOf(originalUrl));
        }

        try {
            URI uri = URI.create(originalUrl.trim());
            if (!uri.isAbsolute() || uri.getHost() == null
                    || !("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))) {
                throw new InvalidUrlException(originalUrl);
            }
            return uri.toString();
        } catch (IllegalArgumentException exception) {
            throw new InvalidUrlException(originalUrl);
        }
    }
}
