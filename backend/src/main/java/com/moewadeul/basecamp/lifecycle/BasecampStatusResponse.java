package com.moewadeul.basecamp.lifecycle;

record BasecampStatusResponse(long basecampId, BasecampStatus status) {

    static BasecampStatusResponse from(BasecampStatusResult result) {
        return new BasecampStatusResponse(result.basecampId(), result.status());
    }
}
