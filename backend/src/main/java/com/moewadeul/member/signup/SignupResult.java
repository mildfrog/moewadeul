package com.moewadeul.member.signup;

import com.moewadeul.member.account.MemberStatus;

record SignupResult(Long memberId, MemberStatus status) {}
