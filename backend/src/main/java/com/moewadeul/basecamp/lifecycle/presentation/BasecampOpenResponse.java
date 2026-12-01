package com.moewadeul.basecamp.lifecycle.presentation;

import com.moewadeul.basecamp.lifecycle.application.BasecampOpenResult;
import com.moewadeul.basecamp.lifecycle.domain.BasecampStatus;

record BasecampOpenResponse(long basecampId, BasecampStatus status) {

    static BasecampOpenResponse from(BasecampOpenResult result) {
        return new BasecampOpenResponse(result.basecampId(), result.status());
    }
}
