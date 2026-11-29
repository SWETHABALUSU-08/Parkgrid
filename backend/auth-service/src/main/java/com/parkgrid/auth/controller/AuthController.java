package com.parkgrid.auth.controller;

import com.parkgrid.auth.entity.User;
import com.parkgrid.auth.repository.UserRepository;
import com.parkgrid.auth.service.JwtService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository repo;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthController(
            UserRepository repo,
            PasswordEncoder encoder,
            JwtService jwt
    ) {
        this.repo = repo;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    public record Register(
            @NotBlank String name,
            @Email @NotBlank String email,
            @NotBlank @Size(min = 6) String password,
            @NotBlank
            @Pattern(
                    regexp = "^[6-9][0-9]{9}$",
                    message = "Enter a valid 10-digit Indian mobile number"
            )
            String phoneNumber
    ) {}

    public record Login(
            @Email @NotBlank String email,
            @NotBlank String password
    ) {}

    @PostMapping("/register")
    public ResponseEntity<?> register(
            @Valid @RequestBody Register request
    ) {

        if (repo.existsByEmail(request.email())) {
            return ResponseEntity
                    .status(HttpStatus.CONFLICT)
                    .body(Map.of(
                            "message",
                            "Email already registered"
                    ));
        }

        User user = new User(
                request.name(),
                request.email(),
                encoder.encode(request.password()),
                request.phoneNumber(),
                User.Role.USER
        );

        repo.save(user);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(Map.of(
                        "message",
                        "Registration successful"
                ));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @Valid @RequestBody Login request
    ) {

        var user = repo
                .findByEmail(request.email())
                .orElse(null);

        if (user == null ||
                !encoder.matches(
                        request.password(),
                        user.getPassword()
                )) {

            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "message",
                            "Invalid email or password"
                    ));
        }

        String token = jwt.create(
                user.getId(),
                user.getEmail(),
                user.getRole().name()
        );

        return ResponseEntity.ok(
                Map.of(
                        "token", token,
                        "userId", user.getId(),
                        "name", user.getName(),
                        "email", user.getEmail(),
                        "role", user.getRole().name()
                )
        );
    }

    @GetMapping("/users/{id}")
    public ResponseEntity<?> getUserById(
            @PathVariable Long id
    ) {

        return repo.findById(id)
                .map(user -> ResponseEntity.ok(
                        Map.of(
                                "userId", user.getId(),
                                "name", user.getName(),
                                "email", user.getEmail(),
                                "phoneNumber",
                                user.getPhoneNumber() == null
                                        ? ""
                                        : user.getPhoneNumber(),
                                "role", user.getRole().name()
                        )
                ))
                .orElseGet(() ->
                        ResponseEntity.notFound().build());
    }
    @GetMapping("/me")
    public ResponseEntity<?> me(
            @RequestHeader(
                    value = "Authorization",
                    required = false
            ) String header
    ) {

        try {

            if (header == null ||
                    !header.startsWith("Bearer ")) {

                return ResponseEntity
                        .status(HttpStatus.UNAUTHORIZED)
                        .build();
            }

            var claims = jwt.parse(
                    header.substring(7)
            );

            var user = repo
                    .findByEmail(claims.getSubject())
                    .orElseThrow();

            return ResponseEntity.ok(
                    Map.of(
                            "userId", user.getId(),
                            "name", user.getName(),
                            "email", user.getEmail(),
                            "role", user.getRole().name(),
                            "phoneNumber",
                            user.getPhoneNumber() == null
                                    ? ""
                                    : user.getPhoneNumber()
                    )
            );

        } catch (Exception e) {

            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "message",
                            "Invalid or expired token"
                    ));
        }
    }
}
