package com.moewadeul.content.image.domain;

import com.moewadeul.common.error.ErrorCode;
import org.springframework.http.HttpStatus;

public enum ImageErrorCode implements ErrorCode {
    IMAGE_UPLOAD_LIMITED(HttpStatus.TOO_MANY_REQUESTS, "올린 뒤 아직 쓰지 않은 사진이 너무 많아요. 잠시 뒤 다시 올려 주세요.");

    private final HttpStatus httpStatus;
    private final String message;

    ImageErrorCode(HttpStatus httpStatus, String message) {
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
