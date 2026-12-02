package com.moewadeul.trust.identity.domain;

import com.moewadeul.common.error.ErrorCode;
import org.springframework.http.HttpStatus;

public enum IdentityErrorCode implements ErrorCode {
    IDENTITY_ALREADY_VERIFIED(HttpStatus.CONFLICT, "이미 본인확인을 마쳤어요."),
    IDENTITY_CI_DUPLICATED(HttpStatus.CONFLICT, "다른 계정으로 이미 본인확인을 마쳤어요. 해당 계정으로 로그인해 주세요."),
    IDENTITY_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "지금은 본인확인을 할 수 없어요. 잠시 뒤 다시 시도해 주세요.");

    private final HttpStatus httpStatus;
    private final String message;

    IdentityErrorCode(HttpStatus httpStatus, String message) {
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
