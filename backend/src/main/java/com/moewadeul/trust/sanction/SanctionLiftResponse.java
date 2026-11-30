package com.moewadeul.trust.sanction;

record SanctionLiftResponse(long sanctionId, String status) {

    static SanctionLiftResponse from(SanctionLiftResult result) {
        return new SanctionLiftResponse(result.sanctionId(), result.status());
    }
}
