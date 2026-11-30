package com.moewadeul.basecamp.membership;

import com.moewadeul.basecamp.lifecycle.BasecampStatus;

record BasecampApproveResponse(int headcount, BasecampStatus status) {

    static BasecampApproveResponse from(BasecampApproveResult result) {
        return new BasecampApproveResponse(result.headcount(), result.status());
    }
}
