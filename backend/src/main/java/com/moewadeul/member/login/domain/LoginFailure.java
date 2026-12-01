package com.moewadeul.member.login.domain;

import java.time.Instant;

public record LoginFailure(Instant failedAt, String ip) {}
