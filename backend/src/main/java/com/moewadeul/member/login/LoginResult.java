package com.moewadeul.member.login;

import com.moewadeul.member.account.MemberRole;
import com.moewadeul.member.account.MemberStatus;
import java.time.Instant;

public record LoginResult(
        long memberId,
        String nickname,
        MemberStatus status,
        boolean emailVerified,
        MemberRole role,
        Instant passwordChangedAt) {}
