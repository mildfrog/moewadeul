package com.moewadeul.basecamp.membership;

import com.moewadeul.basecamp.lifecycle.BasecampApplicationStatus;

record BasecampApplyResponse(long applicationId, BasecampApplicationStatus status) {

    static BasecampApplyResponse from(BasecampApplyResult result) {
        return new BasecampApplyResponse(result.applicationId(), result.status());
    }
}
