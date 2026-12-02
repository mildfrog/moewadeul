package com.moewadeul.trust.sanction.domain;

import com.moewadeul.common.error.ErrorCode;
import org.springframework.http.HttpStatus;

public enum SanctionErrorCode implements ErrorCode {
    SANCTION_INVALID_STATE(HttpStatus.CONFLICT, "이미 해제됐거나 만료된 제재예요. 새로고침해 주세요.");

    private final HttpStatus httpStatus;
    private final String message;

    SanctionErrorCode(HttpStatus httpStatus, String message) {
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
