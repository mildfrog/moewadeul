package com.moewadeul.member.signup.application;

import com.moewadeul.member.account.domain.MemberStatus;

public record SignupResult(Long memberId, MemberStatus status) {}
