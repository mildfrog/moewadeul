package com.moewadeul.basecamp.lifecycle.application;

import com.moewadeul.basecamp.lifecycle.domain.RemovalCause;

public class BasecampLifecycleFixture {

    private final BasecampTransitionService transitionService;
    private final BasecampSanctionCleanupService sanctionCleanupService;

    BasecampLifecycleFixture(
            BasecampTransitionService transitionService, BasecampSanctionCleanupService sanctionCleanupService) {
        this.transitionService = transitionService;
        this.sanctionCleanupService = sanctionCleanupService;
    }

    public void close(long basecampId, long leaderId) {
        transitionService.close(basecampId, leaderId);
    }

    public void cleanUpSanctioned(long memberId) {
        sanctionCleanupService.cleanUp(memberId, RemovalCause.SANCTION);
    }
}
