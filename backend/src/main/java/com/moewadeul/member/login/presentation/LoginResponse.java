package com.moewadeul.member.login.presentation;

import com.moewadeul.member.account.domain.MemberRole;
import com.moewadeul.member.account.domain.MemberStatus;
import com.moewadeul.member.login.application.LoginResult;

record LoginResponse(Long memberId, String nickname, MemberStatus status, MemberRole role) {

    public static LoginResponse from(LoginResult result) {
        return new LoginResponse(result.memberId(), result.nickname(), result.status(), result.role());
    }
}
