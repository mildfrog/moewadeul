package com.moewadeul.member.signup;

import com.moewadeul.member.account.MemberStatus;

record SignupResponse(Long memberId, MemberStatus status) {

    public static SignupResponse from(SignupResult result) {
        return new SignupResponse(result.memberId(), result.status());
    }
}
