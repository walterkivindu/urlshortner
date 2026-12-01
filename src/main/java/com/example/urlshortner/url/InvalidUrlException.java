package com.example.urlshortner.url;

public class InvalidUrlException extends RuntimeException {

    public InvalidUrlException(String value) {
        super("URL must be an absolute HTTP or HTTPS URL: " + value);
    }
}
