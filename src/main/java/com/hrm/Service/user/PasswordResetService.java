package com.hrm.Service.user;

import com.hrm.Entity.token.PasswordResetToken;
import com.hrm.Entity.user.User;
import com.hrm.Exception.AppException;
import com.hrm.Exception.ErrorCode;
import com.hrm.Service.EmailService;
import com.hrm.repository.token.PasswordResetTokenRepository;
import com.hrm.repository.user.UserRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

/**
 * Đặt lại mật khẩu an toàn: token ngẫu nhiên, chỉ lưu hash, dùng 1 lần, có hạn.
 * Mật khẩu mới KHÔNG bao giờ được đưa vào token hay email.
 */
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PasswordResetService {
    UserRepository userRepository;
    PasswordResetTokenRepository tokenRepository;
    EmailService emailService;
    PasswordEncoder passwordEncoder;

    @NonFinal
    @Value("${app.public-url:http://localhost:3000}")
    String publicUrl;

    static final long TOKEN_TTL_MINUTES = 30;
    private static final SecureRandom RANDOM = new SecureRandom();

    /** Gửi link reset. Luôn trả cùng một thông báo để không lộ tài khoản tồn tại hay không. */
    @Transactional
    public String requestReset(String userId, String email) {
        User user = userRepository.findById(userId).orElse(null);
        // Không tiết lộ sự tồn tại của tài khoản; vẫn gửi email nếu có user hợp lệ.
        if (user != null) {
            byte[] raw = new byte[32];
            RANDOM.nextBytes(raw);
            String token = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
            String hash = hash(token);

            tokenRepository.save(PasswordResetToken.builder()
                    .tokenHash(hash)
                    .userId(user.getId())
                    .expiresAt(Instant.now().plus(TOKEN_TTL_MINUTES, ChronoUnit.MINUTES))
                    .used(false)
                    .build());

            String link = publicUrl.replaceAll("/+$", "")
                    + "/users/reset-password/" + user.getId() + "?token=" + token;
            emailService.sendPasswordResetEmail(user.getId(), email, link);
        }
        return "Nếu tài khoản tồn tại, bạn sẽ nhận được email đặt lại mật khẩu.";
    }

    /** Xác nhận token và đổi mật khẩu. Token bị vô hiệu ngay sau khi dùng. */
    @Transactional
    public void confirmReset(String rawToken, String newPassword) {
        if (rawToken == null || rawToken.isBlank())
            throw new AppException(ErrorCode.RESET_TOKEN_INVALID);

        PasswordResetToken record = tokenRepository.findById(hash(rawToken))
                .orElseThrow(() -> new AppException(ErrorCode.RESET_TOKEN_INVALID));

        if (record.isUsed()) throw new AppException(ErrorCode.RESET_TOKEN_INVALID);
        if (record.getExpiresAt().isBefore(Instant.now()))
            throw new AppException(ErrorCode.RESET_TOKEN_EXPIRED);

        User user = userRepository.findById(record.getUserId())
                .orElseThrow(() -> new AppException(ErrorCode.RESET_TOKEN_INVALID));

        user.setPassword(passwordEncoder.encode(newPassword));
        user.setMustChangePassword(false);
        user.setTokenVersion(user.getTokenVersion() + 1);
        userRepository.save(user);

        record.setUsed(true);
        tokenRepository.save(record);
    }

    private static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(64);
            for (byte b : digest) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 không khả dụng", e);
        }
    }
}
