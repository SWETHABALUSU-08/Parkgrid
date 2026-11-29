package com.parkgrid.auth.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.boot.CommandLineRunner;

import com.parkgrid.auth.repository.UserRepository;
import com.parkgrid.auth.entity.User;

@Configuration
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    CommandLineRunner seed(UserRepository repository, PasswordEncoder encoder) {
        return args -> {
            if (!repository.existsByEmail("admin@parkgrid.com")) {
                User admin = new User(
                    "ParkGrid Admin",
                    "admin@parkgrid.com",
                    encoder.encode("admin123"),
                    "9999999999",
                    User.Role.ADMIN
                );

                repository.save(admin);

                System.out.println("Default ParkGrid admin created successfully.");
            } else {
                System.out.println("Default ParkGrid admin already exists.");
            }
        };
    }

    @Bean
    SecurityFilterChain filter(HttpSecurity http) throws Exception {
        return http
            .csrf(csrf -> csrf.disable())
            .cors(cors -> {})
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .authorizeHttpRequests(auth ->
                auth.anyRequest().permitAll()
            )
            .build();
    }
}

