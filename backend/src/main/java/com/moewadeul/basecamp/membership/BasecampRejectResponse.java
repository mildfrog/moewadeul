package com.moewadeul.basecamp.membership;

import com.moewadeul.basecamp.lifecycle.BasecampApplicationStatus;

record BasecampRejectResponse(long applicationId, BasecampApplicationStatus status) {

    static BasecampRejectResponse from(BasecampRejectResult result) {
        return new BasecampRejectResponse(result.applicationId(), result.status());
    }
}
