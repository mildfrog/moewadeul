package com.moewadeul.trust.sanction.presentation;

import com.moewadeul.trust.sanction.application.SanctionLiftResult;

record SanctionLiftResponse(long sanctionId, String status) {

    static SanctionLiftResponse from(SanctionLiftResult result) {
        return new SanctionLiftResponse(result.sanctionId(), result.status());
    }
}
