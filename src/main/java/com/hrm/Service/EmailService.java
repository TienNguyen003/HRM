package com.hrm.Service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class EmailService {
    JavaMailSender mailSender;

    /**
     * Gửi link đặt lại mật khẩu hoàn chỉnh (do PasswordResetService tạo).
     * Link đã chứa token ngẫu nhiên — KHÔNG chứa mật khẩu.
     */
    public void sendPasswordResetEmail(String id, String to, String resetUrl) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject("Password Reset Request");
        message.setText("You requested a password reset. Click the following link to reset your password: "
                + resetUrl + "\nLink có hiệu lực trong 30 phút và chỉ dùng được một lần. "
                + "Nếu bạn không yêu cầu, hãy bỏ qua email này.");

        mailSender.send(message);
    }

    public void sendNotificationSalary(String email, String content, String title) {
        MimeMessage mimeMessage = mailSender.createMimeMessage();

        try {
            MimeMessageHelper messageHelper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

            messageHelper.setTo(email);
            messageHelper.setSubject(title);
            messageHelper.setText(content, true);

            // Gửi email
            mailSender.send(mimeMessage);
        } catch (MessagingException ignored) {

        }
    }
}
