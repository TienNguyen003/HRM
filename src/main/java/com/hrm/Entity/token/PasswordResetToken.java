package com.hrm.Entity.token;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;

/**
 * Token dùng một lần để đặt lại mật khẩu.
 * Chỉ lưu hash của token (SHA-256) — không lưu token thô, không lưu mật khẩu.
 */
@Entity
@Table(name = "password_reset_token")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PasswordResetToken {
    @Id
    @Column(length = 64)
    String tokenHash;

    @Column(nullable = false)
    String userId;

    @Column(nullable = false)
    Instant expiresAt;

    @Column(nullable = false)
    boolean used;
}
