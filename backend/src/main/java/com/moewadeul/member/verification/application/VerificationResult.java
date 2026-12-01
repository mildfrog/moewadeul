package com.moewadeul.member.verification.application;

import com.moewadeul.member.account.domain.MemberStatus;

public record VerificationResult(MemberStatus status) {}
