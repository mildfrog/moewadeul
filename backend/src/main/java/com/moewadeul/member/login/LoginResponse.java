package com.moewadeul.member.login;

import com.moewadeul.member.account.MemberRole;
import com.moewadeul.member.account.MemberStatus;

record LoginResponse(Long memberId, String nickname, MemberStatus status, MemberRole role) {

    public static LoginResponse from(LoginResult result) {
        return new LoginResponse(result.memberId(), result.nickname(), result.status(), result.role());
    }
}
