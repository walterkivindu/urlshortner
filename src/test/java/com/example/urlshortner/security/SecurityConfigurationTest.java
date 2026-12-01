package com.example.urlshortner.security;

import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.example.urlshortner.url.ShortUrl;
import com.example.urlshortner.url.ShortUrlService;
import com.example.urlshortner.url.UrlController;
import com.example.urlshortner.user.UserController;
import com.example.urlshortner.user.UserRepository;
import com.example.urlshortner.user.UserService;
import com.example.urlshortner.user.AppUser;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({UrlController.class, UserController.class})
@Import({SecurityConfig.class, DatabaseUserDetailsService.class, JwtService.class, JwtAuthenticationFilter.class})
@TestPropertySource(properties = "app.security.jwt.secret-base64=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=")
class SecurityConfigurationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ShortUrlService shortUrlService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private UserRepository userRepository;

    @Test
    void permitsOnlyTheRedirectRouteWithoutAuthentication() throws Exception {
        when(shortUrlService.findByShortCode("abc1234"))
                .thenReturn(new ShortUrl("abc1234", "https://example.com", Instant.now()));

        mockMvc.perform(get("/abc1234"))
                .andExpect(status().isFound());

        mockMvc.perform(get("/api/urls/abc1234"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void permitsSwaggerDocumentationWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/api/openapi"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/swagger-ui/index.html"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/openapi/swagger-config"))
                .andExpect(status().isNotFound());
    }

    @Test
    void bootstrapAdminCanCallProtectedEndpointsBeforeAUserExists() throws Exception {
        when(userRepository.findByUsername("bootstrap-admin")).thenReturn(Optional.empty());
        when(userRepository.count()).thenReturn(0L);
        when(shortUrlService.findByShortCode("abc1234"))
                .thenReturn(new ShortUrl("abc1234", "https://example.com", Instant.now()));

        mockMvc.perform(get("/api/urls/abc1234")
                        .with(httpBasic("bootstrap-admin", "changeit")))
                .andExpect(status().isOk());
    }

    @Test
    void disablesBootstrapAdminOnceARealUserExists() throws Exception {
        when(userRepository.findByUsername("bootstrap-admin")).thenReturn(Optional.empty());
        when(userRepository.count()).thenReturn(1L);

        mockMvc.perform(post("/api/urls")
                        .with(httpBasic("bootstrap-admin", "changeit"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"https://example.com\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void bootstrapAdminCanCreateTheFirstAdmin() throws Exception {
        when(userRepository.findByUsername("bootstrap-admin")).thenReturn(Optional.empty());
        when(userRepository.count()).thenReturn(0L);
        when(userService.createAdmin(any()))
                .thenReturn(new AppUser("admin", "ignored", "ADMIN", Instant.now()));

        mockMvc.perform(post("/api/users")
                        .with(httpBasic("bootstrap-admin", "changeit"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"a-secure-password\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void administratorCanListAndInspectUsers() throws Exception {
        AppUser admin = new AppUser("admin", "ignored", "ADMIN", Instant.now());
        when(userRepository.findByUsername("bootstrap-admin")).thenReturn(Optional.empty());
        when(userRepository.count()).thenReturn(0L);
        when(userService.findAll()).thenReturn(List.of(admin));
        when(userService.findByUsername("admin")).thenReturn(admin);

        mockMvc.perform(get("/api/users").with(httpBasic("bootstrap-admin", "changeit")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").value("admin"));

        mockMvc.perform(get("/api/users/admin").with(httpBasic("bootstrap-admin", "changeit")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("admin"));
    }
}
