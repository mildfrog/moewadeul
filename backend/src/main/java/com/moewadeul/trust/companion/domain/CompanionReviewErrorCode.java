package com.moewadeul.trust.companion.domain;

import com.moewadeul.common.error.ErrorCode;
import org.springframework.http.HttpStatus;

public enum CompanionReviewErrorCode implements ErrorCode {
    COMPANION_REVIEW_NOT_ELIGIBLE(HttpStatus.FORBIDDEN, "함께 다녀온 멤버에게만 동행 후기를 남길 수 있어요."),
    COMPANION_REVIEW_DEADLINE_PASSED(HttpStatus.BAD_REQUEST, "동행 후기 작성 기한이 지났어요."),
    COMPANION_REVIEW_DUPLICATED(HttpStatus.CONFLICT, "이미 이 멤버에게 동행 후기를 남겼어요.");

    private final HttpStatus httpStatus;
    private final String message;

    CompanionReviewErrorCode(HttpStatus httpStatus, String message) {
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
