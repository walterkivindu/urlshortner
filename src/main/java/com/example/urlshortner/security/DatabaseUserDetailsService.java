package com.example.urlshortner.security;

import com.example.urlshortner.user.AppUser;
import com.example.urlshortner.user.UserRepository;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class DatabaseUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final String bootstrapUsername;
    private final String bootstrapPassword;
    private final PasswordEncoder passwordEncoder;

    public DatabaseUserDetailsService(
            UserRepository userRepository,
            @Value("${app.security.bootstrap.username}") String bootstrapUsername,
            @Value("${app.security.bootstrap.password}") String bootstrapPassword,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.bootstrapUsername = bootstrapUsername;
        this.bootstrapPassword = bootstrapPassword;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .<UserDetails>map(this::toUserDetails)
                .orElseGet(() -> bootstrapUser(username));
    }

    private UserDetails bootstrapUser(String username) {
        if (userRepository.count() == 0 && bootstrapUsername.equals(username)) {
            return User.withUsername(bootstrapUsername)
                    .password(passwordEncoder.encode(bootstrapPassword))
                    .authorities(List.of(new SimpleGrantedAuthority("ROLE_ADMIN")))
                    .build();
        }
        throw new UsernameNotFoundException("User not found");
    }

    private UserDetails toUserDetails(AppUser user) {
        return User.withUsername(user.getUsername())
                .password(user.getPasswordHash())
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole())))
                .build();
    }
}
