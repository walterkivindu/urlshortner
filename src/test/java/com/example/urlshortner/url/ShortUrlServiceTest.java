package com.example.urlshortner.url;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ShortUrlServiceTest {

    @Mock
    private ShortUrlRepository repository;

    @Mock
    private ShortCodeGenerator shortCodeGenerator;

    @Test
    void createsMappingForValidHttpUrl() {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        ShortUrlService service = new ShortUrlService(repository, shortCodeGenerator, Clock.fixed(now, ZoneOffset.UTC));
        when(shortCodeGenerator.generate()).thenReturn("abc1234");
        when(repository.existsByShortCode("abc1234")).thenReturn(false);
        when(repository.save(any(ShortUrl.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ShortUrl result = service.create("https://example.com/somewhere");

        assertThat(result.getShortCode()).isEqualTo("abc1234");
        assertThat(result.getOriginalUrl()).isEqualTo("https://example.com/somewhere");
        assertThat(result.getCreatedAt()).isEqualTo(now);
    }

    @Test
    void rejectsNonHttpUrl() {
        ShortUrlService service = new ShortUrlService(repository, shortCodeGenerator, Clock.systemUTC());

        assertThatThrownBy(() -> service.create("ftp://example.com/file"))
                .isInstanceOf(InvalidUrlException.class);
    }

    @Test
    void throwsWhenCodeDoesNotExist() {
        ShortUrlService service = new ShortUrlService(repository, shortCodeGenerator, Clock.systemUTC());
        when(repository.findByShortCode("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findByShortCode("missing"))
                .isInstanceOf(ShortUrlNotFoundException.class);
    }
}
