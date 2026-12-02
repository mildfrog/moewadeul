package com.moewadeul.program.enrollment.application;

import com.moewadeul.common.event.TrustEvents;
import com.moewadeul.outbox.event.domain.OutboxEventHandler;
import com.moewadeul.outbox.event.domain.OutboxMessage;
import com.moewadeul.program.enrollment.domain.ProgramCancelReason;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
class SanctionProgramCleanupHandler implements OutboxEventHandler {

    private final ProgramSanctionCleanupService cleanupService;

    SanctionProgramCleanupHandler(ProgramSanctionCleanupService cleanupService) {
        this.cleanupService = cleanupService;
    }

    @Override
    public Set<String> eventTypes() {
        return Set.of(TrustEvents.SANCTION_PROGRAM_CLEANUP);
    }

    @Override
    public void handle(OutboxMessage message) {
        cleanupService.cleanUp(message.aggregateId(), ProgramCancelReason.SANCTIONED);
    }
}
