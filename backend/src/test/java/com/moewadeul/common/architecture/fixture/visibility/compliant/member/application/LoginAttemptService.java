package com.moewadeul.common.architecture.fixture.visibility.compliant.member.application;

import com.moewadeul.common.architecture.fixture.visibility.compliant.member.domain.LoginHistoryRepository;

class LoginAttemptService {

    private final LoginHistoryRepository repository;

    LoginAttemptService(LoginHistoryRepository repository) {
        this.repository = repository;
    }

    int failureCount(String email) {
        return repository.findFailures(email).size();
    }
}
