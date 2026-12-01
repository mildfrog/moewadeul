package com.moewadeul.common.architecture.fixture.violation.nfr11.leak.admin.api;

import java.util.Map;

public record MemberSummary(long id, String nickname, Map<String, ContactBlock> contacts) {}
