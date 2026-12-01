package com.moewadeul.basecamp.lifecycle.presentation;

import com.moewadeul.basecamp.lifecycle.application.BasecampStatusResult;
import com.moewadeul.basecamp.lifecycle.domain.BasecampStatus;

record BasecampStatusResponse(long basecampId, BasecampStatus status) {

    static BasecampStatusResponse from(BasecampStatusResult result) {
        return new BasecampStatusResponse(result.basecampId(), result.status());
    }
}
