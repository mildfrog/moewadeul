package com.moewadeul.trust.report.domain;

import com.moewadeul.common.error.ErrorCode;
import org.springframework.http.HttpStatus;

public enum MemberReportErrorCode implements ErrorCode {
    REPORT_NOT_ELIGIBLE(HttpStatus.FORBIDDEN, "같은 베이스캠프에 신청했거나 함께한 회원만 신고할 수 있어요."),
    REPORT_DUPLICATED(HttpStatus.CONFLICT, "이미 신고를 접수했어요."),
    REPORT_INVALID_STATE(HttpStatus.CONFLICT, "이미 처리된 신고예요. 새로고침해 주세요.");

    private final HttpStatus httpStatus;
    private final String message;

    MemberReportErrorCode(HttpStatus httpStatus, String message) {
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
