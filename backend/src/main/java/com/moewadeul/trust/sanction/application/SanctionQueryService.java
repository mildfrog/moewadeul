package com.moewadeul.trust.sanction.application;

import com.moewadeul.basecamp.lifecycle.domain.SuspensionLookup;
import com.moewadeul.trust.sanction.domain.SanctionRepository;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class SanctionQueryService implements SuspensionLookup {

    private final SanctionRepository sanctionRepository;
    private final Clock clock;

    @Transactional(readOnly = true)
    @Override
    public boolean hasActiveSuspension(long memberId) {
        return sanctionRepository.existsActiveSuspension(memberId, clock.instant());
    }
}
