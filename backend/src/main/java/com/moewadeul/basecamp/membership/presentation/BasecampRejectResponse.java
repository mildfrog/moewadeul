package com.moewadeul.basecamp.membership.presentation;

import com.moewadeul.basecamp.lifecycle.domain.BasecampApplicationStatus;
import com.moewadeul.basecamp.membership.application.BasecampRejectResult;

record BasecampRejectResponse(long applicationId, BasecampApplicationStatus status) {

    static BasecampRejectResponse from(BasecampRejectResult result) {
        return new BasecampRejectResponse(result.applicationId(), result.status());
    }
}
