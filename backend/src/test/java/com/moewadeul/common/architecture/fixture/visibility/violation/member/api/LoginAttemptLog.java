package com.moewadeul.common.architecture.fixture.visibility.violation.member.api;

import java.util.List;

public interface LoginAttemptLog {

    List<FailedLogin> recent();
}
