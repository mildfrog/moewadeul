package com.moewadeul.basecamp.membership.presentation;

import com.moewadeul.basecamp.lifecycle.domain.BasecampApplicationStatus;
import com.moewadeul.basecamp.membership.application.BasecampApplyResult;

record BasecampApplyResponse(long applicationId, BasecampApplicationStatus status) {

    static BasecampApplyResponse from(BasecampApplyResult result) {
        return new BasecampApplyResponse(result.applicationId(), result.status());
    }
}
