package com.example.urlshortner.url;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "URLs", description = "Create and inspect shortened URL mappings")
public class UrlController {

    private final ShortUrlService shortUrlService;

    public UrlController(ShortUrlService shortUrlService) {
        this.shortUrlService = shortUrlService;
    }

    @PostMapping("/api/urls")
    @Operation(summary = "Create a shortened URL", description = "Validates and persists an absolute HTTP or HTTPS URL.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "URL mapping created"),
            @ApiResponse(
                    responseCode = "400",
                    description = "Request body is invalid or the URL is not an absolute HTTP/HTTPS URL",
                    content = @Content(schema = @Schema(implementation = ApiExceptionHandler.ApiError.class)))
    })
    public ResponseEntity<ShortUrlResponse> create(@Valid @RequestBody CreateShortUrlRequest request) {
        ShortUrl shortUrl = shortUrlService.create(request.url());
        String shortUrlLocation = shortUrlLocation(shortUrl.getShortCode());
        return ResponseEntity.created(URI.create(shortUrlLocation))
                .body(toResponse(shortUrl, shortUrlLocation));
    }

    @GetMapping("/api/urls/{shortCode}")
    @Operation(summary = "Get shortened URL metadata")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "URL mapping found"),
            @ApiResponse(
                    responseCode = "404",
                    description = "No mapping exists for the supplied code",
                    content = @Content(schema = @Schema(implementation = ApiExceptionHandler.ApiError.class)))
    })
    public ShortUrlResponse getMetadata(
            @Parameter(description = "Seven-character, case-sensitive short code", example = "abc1234")
            @PathVariable String shortCode) {
        ShortUrl shortUrl = shortUrlService.findByShortCode(shortCode);
        return toResponse(shortUrl, shortUrlLocation(shortCode));
    }

    @GetMapping("/{shortCode}")
    @Operation(summary = "Redirect to the original URL")
    @ApiResponses({
            @ApiResponse(responseCode = "302", description = "Redirect to the original URL"),
            @ApiResponse(
                    responseCode = "404",
                    description = "No mapping exists for the supplied code",
                    content = @Content(schema = @Schema(implementation = ApiExceptionHandler.ApiError.class)))
    })
    @Tag(name = "Redirects", description = "Resolve a short code to its original URL")
    public ResponseEntity<Void> redirect(
            @Parameter(description = "Seven-character, case-sensitive short code", example = "abc1234")
            @PathVariable String shortCode) {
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
