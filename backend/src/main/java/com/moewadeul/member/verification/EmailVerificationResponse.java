package com.moewadeul.member.verification;

import com.moewadeul.member.account.MemberStatus;

record EmailVerificationResponse(MemberStatus status) {

    public static EmailVerificationResponse from(VerificationResult result) {
        return new EmailVerificationResponse(result.status());
    }
}
