package com.moewadeul.common.architecture.fixture.visibility.compliant.member.application;

import com.moewadeul.common.architecture.fixture.visibility.compliant.member.api.SignupResult;

class SignupService {

    SignupResult.Detail detail() {
        return new SignupResult.Detail();
    }
}
