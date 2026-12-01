package com.moewadeul.member.verification.presentation;

import jakarta.validation.constraints.NotBlank;

record EmailVerificationRequest(
        @NotBlank(message = "인증 코드를 입력해 주세요.") String code) {

    @Override
    public String toString() {
        return "EmailVerificationRequest[***]";
    }
}
