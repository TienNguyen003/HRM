package com.hrm.Exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** Lỗi cho public surface: HTTP status + {message} (không dùng ApiResponse.code int). */
@Getter
public class PublicApiException extends RuntimeException {
    private final HttpStatus status;
    private final String errorCode;

    public PublicApiException(HttpStatus status, String message) {
        this(status, message, null);
    }

    public PublicApiException(HttpStatus status, String message, String errorCode) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
    }
}
