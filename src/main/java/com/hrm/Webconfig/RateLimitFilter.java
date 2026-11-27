package com.hrm.Webconfig;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Giới hạn số lần đăng nhập theo IP (chống brute-force).
 * Dùng bộ nhớ process — đủ cho một instance; multi-instance cần Redis sau này.
 */
@Component
public class RateLimitFilter extends OncePerRequestFilter {
    static final int MAX_ATTEMPTS = 10;
    static final long WINDOW_SECONDS = 60;

    private final Map<String, Window> attempts = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !"/api/auth/token".equals(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String ip = clientIp(request);
        long now = Instant.now().getEpochSecond();
        Window window = attempts.compute(ip, (key, old) ->
                old == null || now - old.start >= WINDOW_SECONDS ? new Window(now) : old);
        synchronized (window) {
            if (window.count >= MAX_ATTEMPTS) {
                response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                Map<String, Object> body = new LinkedHashMap<>();
                body.put("code", 4290001);
                body.put("message", "Quá nhiều lần đăng nhập. Vui lòng thử lại sau 60 giây.");
                response.getWriter().write(objectMapper.writeValueAsString(body));
                return;
            }
            window.count++;
        }
        chain.doFilter(request, response);
        if (attempts.size() > 10_000) attempts.entrySet().removeIf(e -> now - e.getValue().start >= WINDOW_SECONDS);
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) return forwarded.split(",")[0].trim();
        String real = request.getHeader("X-Real-IP");
        return real != null && !real.isBlank() ? real : request.getRemoteAddr();
    }

    private static final class Window {
        final long start;
        int count;
        Window(long start) { this.start = start; this.count = 0; }
    }
}
