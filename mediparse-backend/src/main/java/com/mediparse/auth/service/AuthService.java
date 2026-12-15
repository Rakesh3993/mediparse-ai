package com.mediparse.auth.service;

import com.mediparse.auth.dto.*;
import com.mediparse.auth.entity.RefreshToken;
import com.mediparse.auth.repository.RefreshTokenRepository;
import com.mediparse.common.exception.ConflictException;
import com.mediparse.common.exception.UnauthorizedException;
import com.mediparse.security.JwtService;
import com.mediparse.security.UserPrincipal;
import com.mediparse.user.dto.UserResponse;
import com.mediparse.user.entity.User;
import com.mediparse.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("EMAIL_EXISTS", "An account with this email already exists");
        }

        User user = User.builder()
                .fullName(request.fullName().trim())
                .email(normalizedEmail)
                .phoneNumber(request.phoneNumber() != null ? request.phoneNumber().trim() : null)
                .passwordHash(passwordEncoder.encode(request.password()))
                .enabled(true)
                .build();

        user = userRepository.save(user);
        log.info("Registered new user {}", user.getId());
        return issueTokens(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email().trim().toLowerCase(), request.password())
        );
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        User user = userRepository.findById(principal.getUserId())
                .orElseThrow(() -> new UnauthorizedException("Invalid credentials"));
        return issueTokens(user);
    }

    @Transactional
    public AuthResponse refresh(RefreshTokenRequest request) {
        String rawToken = request.refreshToken();
        if (!jwtService.isValidRefreshToken(rawToken)) {
            throw new UnauthorizedException("Invalid refresh token");
        }

        String tokenHash = sha256Hex(rawToken);
        RefreshToken existing = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new UnauthorizedException("Refresh token not recognized"));

        if (existing.isRevoked()) {
            log.warn("Detected refresh token reuse for user {}", existing.getUserId());
            refreshTokenRepository.revokeAllByUserId(existing.getUserId());
            throw new UnauthorizedException("Refresh token has been revoked");
        }

        if (existing.getExpiresAt().isBefore(Instant.now())) {
            existing.setRevoked(true);
            refreshTokenRepository.save(existing);
            throw new UnauthorizedException("Refresh token has expired");
        }

        User user = userRepository.findById(existing.getUserId())
                .orElseThrow(() -> new UnauthorizedException("User not found"));
        if (!user.isEnabled()) {
            throw new UnauthorizedException("User account is disabled");
        }

        AuthResponse response = issueTokens(user);
        RefreshToken replacement = refreshTokenRepository.findByTokenHash(sha256Hex(response.refreshToken()))
                .orElse(null);
        existing.setRevoked(true);
        if (replacement != null) {
            existing.setReplacedByTokenId(replacement.getId());
        }
        refreshTokenRepository.save(existing);
        return response;
    }

    @Transactional
    public void logout(UUID userId, LogoutRequest request) {
        if (request != null && request.refreshToken() != null && !request.refreshToken().isBlank()) {
            String hash = sha256Hex(request.refreshToken());
            refreshTokenRepository.findByTokenHash(hash).ifPresent(token -> {
                if (token.getUserId().equals(userId)) {
                    token.setRevoked(true);
                    refreshTokenRepository.save(token);
                }
            });
        } else {
            refreshTokenRepository.revokeAllByUserId(userId);
        }
    }

    private AuthResponse issueTokens(User user) {
        UserPrincipal principal = new UserPrincipal(user);
        String accessToken = jwtService.generateAccessToken(principal);
        String refreshToken = jwtService.generateRefreshToken(principal);

        RefreshToken entity = RefreshToken.builder()
                .userId(user.getId())
                .tokenHash(sha256Hex(refreshToken))
                .expiresAt(jwtService.getRefreshExpiryInstant())
                .revoked(false)
                .build();
        refreshTokenRepository.save(entity);

        return new AuthResponse(
                accessToken,
                refreshToken,
                "Bearer",
                jwtService.getAccessExpirationSeconds(),
                UserResponse.from(user)
        );
    }

    private String sha256Hex(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
