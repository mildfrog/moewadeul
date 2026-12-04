package com.moewadeul.common.architecture.fixture.violation.admin.leak.admin.console.application;

import com.moewadeul.common.architecture.fixture.violation.admin.leak.admin.console.domain.ContactBlock;
import java.util.Map;

public record MemberSummary(long id, String nickname, Map<String, ContactBlock> contacts) {}
