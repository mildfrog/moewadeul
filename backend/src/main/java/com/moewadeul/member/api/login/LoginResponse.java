package com.moewadeul.member.api.login;

import com.moewadeul.member.application.login.LoginResult;
import com.moewadeul.member.domain.MemberRole;
import com.moewadeul.member.domain.MemberStatus;

record LoginResponse(Long memberId, String nickname, MemberStatus status, MemberRole role) {

    public static LoginResponse from(LoginResult result) {
        return new LoginResponse(result.memberId(), result.nickname(), result.status(), result.role());
    }
}
