package com.moewadeul.member.login;

import java.time.Instant;

public record LoginFailure(Instant failedAt, String ip) {}
