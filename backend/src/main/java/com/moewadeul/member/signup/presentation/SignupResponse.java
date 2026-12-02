package com.moewadeul.member.signup.presentation;

import com.moewadeul.member.account.domain.MemberStatus;
import com.moewadeul.member.signup.application.SignupResult;

record SignupResponse(Long memberId, MemberStatus status) {

    public static SignupResponse from(SignupResult result) {
        return new SignupResponse(result.memberId(), result.status());
    }
}
