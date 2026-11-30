package com.moewadeul.member.signup;

import com.moewadeul.member.account.MemberStatus;

public record SignupResult(Long memberId, MemberStatus status) {}
