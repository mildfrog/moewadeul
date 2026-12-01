package com.moewadeul.basecamp.lifecycle;

record BasecampOpenResponse(long basecampId, BasecampStatus status) {

    static BasecampOpenResponse from(BasecampOpenResult result) {
        return new BasecampOpenResponse(result.basecampId(), result.status());
    }
}
