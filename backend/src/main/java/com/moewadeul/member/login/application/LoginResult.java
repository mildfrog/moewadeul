package com.moewadeul.member.login.application;

import com.moewadeul.member.account.domain.MemberRole;
import com.moewadeul.member.account.domain.MemberStatus;
import java.time.Instant;

public record LoginResult(
        long memberId,
        String nickname,
        MemberStatus status,
        boolean emailVerified,
        MemberRole role,
        Instant passwordChangedAt) {}
