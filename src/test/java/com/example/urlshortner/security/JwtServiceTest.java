package com.example.urlshortner.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

class JwtServiceTest {

    private static final String TEST_SECRET_BASE64 = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";

    @Test
    void issuesAndAuthenticatesBearerTokens() {
        JwtService service = new JwtService(TEST_SECRET_BASE64, 60);
        Authentication source = new UsernamePasswordAuthenticationToken(
                "admin", null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        JwtService.Token token = service.issue(source);
        Authentication authenticated = service.authenticate(token.value());

        assertThat(token.value()).isNotBlank();
        assertThat(token.expiresAt()).isAfter(java.time.Instant.now());
        assertThat(authenticated.getName()).isEqualTo("admin");
        assertThat(authenticated.getAuthorities())
                .extracting("authority")
                .containsExactly("ROLE_ADMIN");
    }
}
