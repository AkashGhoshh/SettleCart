package com.java.settlecart.service;

import com.java.settlecart.dto.request.LoginRequest;
import com.java.settlecart.dto.request.RefreshRequest;
import com.java.settlecart.dto.request.RegisterRequest;
import com.java.settlecart.dto.response.AuthResponse;
import com.java.settlecart.dto.response.UserResponse;
import com.java.settlecart.entity.Role;
import com.java.settlecart.entity.User;
import com.java.settlecart.entity.Wallet;
import com.java.settlecart.repository.jpa.UserRepository;
import com.java.settlecart.repository.jpa.WalletRepository;
import com.java.settlecart.security.JwtService;
import com.java.settlecart.security.JwtAuthFilter;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.MDC;

import java.math.BigDecimal;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        Role role = request.role() != null ? request.role() : Role.CUSTOMER;

        if (role == Role.ADMIN || role == Role.SUPER_ADMIN) {
            throw new IllegalArgumentException("Cannot self-register with privileged role");
        }
        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email is already registered");
        }

        User user = User.builder()
                .fullName(request.fullName().trim())
                .email(email)
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(role)
                .build();
        user = userRepository.save(user);

        // Atomic: created inside the same @Transactional block as User
        Wallet wallet = Wallet.builder()
                .user(user)
                .availableBalance(BigDecimal.ZERO)
                .pendingBalance(BigDecimal.ZERO)
                .currency("INR")
                .build();
        walletRepository.save(wallet);
        MDC.put(JwtAuthFilter.MDC_USER_CODE, user.getUserCode());

        log.info("Registered new userId={} role={}", user.getId(), user.getRole());
        return issueTokens(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = normalizeEmail(request.email());

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));

        if (!user.isEnabled()) {
            throw new IllegalArgumentException("Account is disabled");
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid email or password");
        }
        MDC.put(JwtAuthFilter.MDC_USER_CODE, user.getUserCode());

        log.info("User logged in userId={} role={}", user.getId(), user.getRole());
        return issueTokens(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse refresh(RefreshRequest request) {
        Claims claims;
        try {
            claims = jwtService.parseAndValidate(request.refreshToken());
        } catch (JwtException | IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid or expired refresh token");
        }

        String tokenType = claims.get(JwtService.CLAIM_TYPE, String.class);
        if (!JwtService.TYPE_REFRESH.equals(tokenType)) {
            throw new IllegalArgumentException("Token is not a refresh token");
        }

        UUID userId = jwtService.extractUserId(claims);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (!user.isEnabled()) {
            throw new IllegalArgumentException("Account is disabled");
        }
        MDC.put(JwtAuthFilter.MDC_USER_CODE, user.getUserCode());

        log.debug("Refreshed tokens for userId={}", user.getId());
        return issueTokens(user);
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return UserResponse.from(user);
    }

    private AuthResponse issueTokens(User user) {
        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);
        return AuthResponse.of(
                accessToken,
                refreshToken,
                jwtService.getAccessTokenExpirationSeconds(),
                UserResponse.from(user));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }
}