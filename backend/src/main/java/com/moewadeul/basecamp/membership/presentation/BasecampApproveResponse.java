package com.moewadeul.basecamp.membership.presentation;

import com.moewadeul.basecamp.lifecycle.domain.BasecampStatus;
import com.moewadeul.basecamp.membership.application.BasecampApproveResult;

record BasecampApproveResponse(int headcount, BasecampStatus status) {

    static BasecampApproveResponse from(BasecampApproveResult result) {
        return new BasecampApproveResponse(result.headcount(), result.status());
    }
}
