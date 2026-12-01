package com.example.urlshortner.url;

import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
public class UrlController {

    private final ShortUrlService shortUrlService;

    public UrlController(ShortUrlService shortUrlService) {
        this.shortUrlService = shortUrlService;
    }

    @PostMapping("/api/urls")
    public ResponseEntity<ShortUrlResponse> create(@Valid @RequestBody CreateShortUrlRequest request) {
        ShortUrl shortUrl = shortUrlService.create(request.url());
        String shortUrlLocation = shortUrlLocation(shortUrl.getShortCode());
        return ResponseEntity.created(URI.create(shortUrlLocation))
                .body(toResponse(shortUrl, shortUrlLocation));
    }

    @GetMapping("/api/urls/{shortCode}")
    public ShortUrlResponse getMetadata(@PathVariable String shortCode) {
        ShortUrl shortUrl = shortUrlService.findByShortCode(shortCode);
        return toResponse(shortUrl, shortUrlLocation(shortCode));
    }

    @GetMapping("/{shortCode}")
    public ResponseEntity<Void> redirect(@PathVariable String shortCode) {
        ShortUrl shortUrl = shortUrlService.findByShortCode(shortCode);
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(shortUrl.getOriginalUrl()))
                .build();
    }

    private String shortUrlLocation(String shortCode) {
        return ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/{shortCode}")
                .buildAndExpand(shortCode)
                .toUriString();
    }

    private ShortUrlResponse toResponse(ShortUrl shortUrl, String shortUrlLocation) {
        return new ShortUrlResponse(
                shortUrl.getShortCode(),
                shortUrl.getOriginalUrl(),
                shortUrlLocation,
                shortUrl.getCreatedAt());
    }
}
