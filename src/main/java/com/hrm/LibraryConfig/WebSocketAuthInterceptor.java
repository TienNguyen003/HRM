package com.hrm.LibraryConfig;

import com.hrm.Exception.AppException;
import com.hrm.Webconfig.CustomJwtDecoder;
import com.hrm.repository.user.UserRepository;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;

/** Bắt buộc JWT hợp lệ trên lệnh STOMP CONNECT; lưu userId vào session để gửi riêng. */
@Component
public class WebSocketAuthInterceptor implements ChannelInterceptor {
    private final JwtDecoder jwtDecoder;
    private final UserRepository userRepository;

    public WebSocketAuthInterceptor(CustomJwtDecoder jwtDecoder, UserRepository userRepository) {
        this.jwtDecoder = jwtDecoder;
        this.userRepository = userRepository;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || !StompCommand.CONNECT.equals(accessor.getCommand())) return message;

        String bearer = accessor.getFirstNativeHeader("Authorization");
        if (bearer == null || !bearer.startsWith("Bearer ")) {
            throw new JwtException("Thiếu Authorization header cho WebSocket");
        }
        Jwt jwt = jwtDecoder.decode(bearer.substring(7));
        String username = jwt.getSubject();
        var user = userRepository.findByUsername(username)
                .orElseThrow(() -> new JwtException("Người dùng không tồn tại"));
        if (user.getStatus() == 0) throw new JwtException("Tài khoản đã bị khóa");

        accessor.setUser(() -> user.getId());
        accessor.getSessionAttributes().put("userId", user.getId());
        return message;
    }
}
