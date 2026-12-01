package com.example.urlshortner.url;

public class ShortUrlNotFoundException extends RuntimeException {

    public ShortUrlNotFoundException(String shortCode) {
        super("No URL exists for short code: " + shortCode);
    }
}
