package com.moewadeul.idempotency.execution.domain;

import com.moewadeul.common.error.ErrorCode;
import org.springframework.http.HttpStatus;

public enum IdempotencyErrorCode implements ErrorCode {
    IDEMPOTENCY_KEY_REQUIRED(HttpStatus.BAD_REQUEST, "요청을 처리하지 못했어요. 새로고침한 뒤 다시 시도해 주세요."),
    IDEMPOTENCY_KEY_REUSED(HttpStatus.UNPROCESSABLE_CONTENT, "요청을 처리하지 못했어요. 새로고침한 뒤 다시 시도해 주세요."),
    IDEMPOTENCY_IN_PROGRESS(HttpStatus.CONFLICT, "이전 요청을 처리하고 있어요. 잠시만 기다려 주세요.");

    private final HttpStatus httpStatus;
    private final String message;

    IdempotencyErrorCode(HttpStatus httpStatus, String message) {
        this.httpStatus = httpStatus;
        this.message = message;
    }

    @Override
    public HttpStatus httpStatus() {
        return httpStatus;
    }

    @Override
    public String message() {
        return message;
    }
}
