package com.doubtforum.service;

import com.doubtforum.dto.AuthResponse;
import com.doubtforum.dto.LoginRequest;
import com.doubtforum.dto.RegisterRequest;
import com.doubtforum.dto.UserResponse;
import com.doubtforum.entity.User;
import com.doubtforum.exception.DuplicateResourceException;
import com.doubtforum.exception.FieldValidationException;
import com.doubtforum.repository.UserRepository;
import com.doubtforum.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Map;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final String collegeEmailDomain;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService,
                       @Value("${app.college-email-domain:college.edu}") String collegeEmailDomain) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.collegeEmailDomain = collegeEmailDomain;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String suffix = "@" + collegeEmailDomain.trim().toLowerCase(Locale.ROOT);
        if (!email.endsWith(suffix)) {
            throw new FieldValidationException(Map.of(
                    "email", "Register with your college email address"));
        }
        if (userRepository.findByEmail(email).isPresent()) {
            throw new DuplicateResourceException("Email is already registered");
        }
        User user = new User();
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        userRepository.save(user);
        return new AuthResponse(jwtService.generateToken(user), UserResponse.from(user));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmail(email)
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));
        return new AuthResponse(jwtService.generateToken(user), UserResponse.from(user));
    }
}
