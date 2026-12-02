package com.moewadeul.basecamp.lifecycle.application;

import com.moewadeul.basecamp.lifecycle.domain.RemovalCause;
import com.moewadeul.common.event.TrustEvents;
import com.moewadeul.outbox.event.domain.OutboxEventHandler;
import com.moewadeul.outbox.event.domain.OutboxMessage;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
class WithdrawalBasecampCleanupHandler implements OutboxEventHandler {

    private final BasecampSanctionCleanupService cleanupService;

    WithdrawalBasecampCleanupHandler(BasecampSanctionCleanupService cleanupService) {
        this.cleanupService = cleanupService;
    }

    @Override
    public Set<String> eventTypes() {
        return Set.of(TrustEvents.WITHDRAWAL_BASECAMP_CLEANUP);
    }

    @Override
    public void handle(OutboxMessage message) {
        cleanupService.cleanUp(message.aggregateId(), RemovalCause.WITHDRAWAL);
    }
}
