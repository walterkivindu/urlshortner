package com.example.urlshortner.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "URL Shortener API",
                version = "1.0.0",
                description = "Create short links and resolve them to their original HTTP or HTTPS URLs."),
        tags = {
                @Tag(name = "URLs", description = "Create and inspect shortened URL mappings"),
                @Tag(name = "Redirects", description = "Resolve a short code to its original URL")
        })
public class OpenApiConfig {
}
