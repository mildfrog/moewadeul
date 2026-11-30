package com.moewadeul.trust.api.admin;

import com.moewadeul.trust.application.sanction.SanctionLiftResult;

record SanctionLiftResponse(long sanctionId, String status) {

    static SanctionLiftResponse from(SanctionLiftResult result) {
        return new SanctionLiftResponse(result.sanctionId(), result.status());
    }
}
