package com.moewadeul.member.verification.presentation;

import com.moewadeul.member.account.domain.MemberStatus;
import com.moewadeul.member.verification.application.VerificationResult;

record EmailVerificationResponse(MemberStatus status) {

    public static EmailVerificationResponse from(VerificationResult result) {
        return new EmailVerificationResponse(result.status());
    }
}
