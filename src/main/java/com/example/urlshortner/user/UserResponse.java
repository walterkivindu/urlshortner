package com.example.urlshortner.user;

import java.time.Instant;

public record UserResponse(String username, String role, Instant createdAt) {
}
