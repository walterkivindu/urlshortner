package com.example.urlshortner.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
        @NotBlank
        @Pattern(regexp = "[A-Za-z0-9._-]{3,100}") String username,
        @NotBlank @Size(min = 12, max = 128) String password) {
}
