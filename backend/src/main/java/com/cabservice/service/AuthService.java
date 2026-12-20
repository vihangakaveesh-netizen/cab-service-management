package com.cabservice.service;

import com.cabservice.domain.AppUser;
import com.cabservice.domain.Role;
import com.cabservice.dto.AuthResponse;
import com.cabservice.dto.LoginRequest;
import com.cabservice.dto.RegisterRequest;
import com.cabservice.repository.UserRepository;
import com.cabservice.security.JwtService;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        AppUser user = users.findByEmail(email)
                .filter(u -> encoder.matches(req.password(), u.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        return toResponse(user);
    }

    /** Public registration always creates a CUSTOMER; staff accounts are seeded or created by admins. */
    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Email is already registered");
        }
        AppUser user = users.save(new AppUser(email, encoder.encode(req.password()),
                req.fullName().trim(), Role.CUSTOMER));
        return toResponse(user);
    }

    private AuthResponse toResponse(AppUser user) {
        return new AuthResponse(jwt.issue(user.getEmail(), user.getRole()),
                user.getEmail(), user.getFullName(), user.getRole());
    }
}
