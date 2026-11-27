package com.hrm.hrm;

import com.hrm.Entity.token.PasswordResetToken;
import com.hrm.Entity.user.User;
import com.hrm.Service.user.PasswordResetService;
import com.hrm.repository.token.PasswordResetTokenRepository;
import com.hrm.repository.user.UserRepository;
import com.hrm.Exception.AppException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PasswordResetSecurityTest {

    @Autowired PasswordResetService service;
    @Autowired PasswordResetTokenRepository tokenRepository;
    @Autowired UserRepository userRepository;
    @Autowired PasswordEncoder passwordEncoder;

    private User newUser() {
        return userRepository.save(User.builder()
                .username("reset-" + UUID.randomUUID().toString().substring(0, 8))
                .password(passwordEncoder.encode("old-password"))
                .status(1)
                .tokenVersion(0)
                .build());
    }

    @Test
    void requestReset_storesOnlyHash_neverStoresRawTokenOrPassword() {
        User user = newUser();
        // EmailService không gửi thật trong test profile (mail localhost:25) — service vẫn lưu token trước khi gửi.
        try {
            service.requestReset(user.getId(), "test@example.com");
        } catch (Exception ignored) {
            // Không có SMTP trong test; chỉ cần kiểm tra token đã được lưu dưới dạng hash.
        }

        assertThat(tokenRepository.count()).isGreaterThan(0);
        PasswordResetToken stored = tokenRepository.findAll().get(0);
        assertThat(stored.getTokenHash()).hasSize(64).doesNotContain("old-password");
        assertThat(stored.getUserId()).isEqualTo(user.getId());
    }

    @Test
    void confirmReset_changesPassword_bumpsVersion_andTokenIsSingleUse() {
        User user = newUser();
        String rawToken = "raw-token-" + UUID.randomUUID();
        // Tạo record bằng hash SHA-256 y hệt service.
        java.security.MessageDigest md = null;
        try {
            md = java.security.MessageDigest.getInstance("SHA-256");
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
        String sha256 = java.util.HexFormat.of().formatHex(
                md.digest(rawToken.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        tokenRepository.save(PasswordResetToken.builder()
                .tokenHash(sha256)
                .userId(user.getId())
                .expiresAt(Instant.now().plus(30, ChronoUnit.MINUTES))
                .used(false)
                .build());

        service.confirmReset(rawToken, "new-password");

        User reloaded = userRepository.findById(user.getId()).orElseThrow();
        assertThat(passwordEncoder.matches("new-password", reloaded.getPassword())).isTrue();
        assertThat(reloaded.getTokenVersion()).isEqualTo(1);
        assertThat(tokenRepository.findById(sha256).orElseThrow().isUsed()).isTrue();

        assertThatThrownBy(() -> service.confirmReset(rawToken, "another-password"))
                .isInstanceOf(AppException.class);
    }

    @Test
    void confirmReset_expiredToken_isRejected() {
        User user = newUser();
        String rawToken = "expired-" + UUID.randomUUID();
        java.security.MessageDigest md;
        try {
            md = java.security.MessageDigest.getInstance("SHA-256");
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
        String sha256 = java.util.HexFormat.of().formatHex(
                md.digest(rawToken.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        tokenRepository.save(PasswordResetToken.builder()
                .tokenHash(sha256)
                .userId(user.getId())
                .expiresAt(Instant.now().minus(1, ChronoUnit.MINUTES))
                .used(false)
                .build());

        assertThatThrownBy(() -> service.confirmReset(rawToken, "new-password"))
                .isInstanceOf(AppException.class);
    }
}
