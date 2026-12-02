package com.moewadeul.trust.profile.domain;

import com.moewadeul.common.error.ErrorCode;
import org.springframework.http.HttpStatus;

public enum TrustErrorCode implements ErrorCode {
    TRUST_LEVEL_INSUFFICIENT(HttpStatus.FORBIDDEN, "신뢰 단계가 부족해요. 내 정보에서 단계 조건을 확인할 수 있어요.");

    private final HttpStatus httpStatus;
    private final String message;

    TrustErrorCode(HttpStatus httpStatus, String message) {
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
