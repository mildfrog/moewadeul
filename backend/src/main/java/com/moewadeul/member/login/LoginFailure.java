package com.moewadeul.member.login;

import java.time.Instant;

record LoginFailure(Instant failedAt, String ip) {}
