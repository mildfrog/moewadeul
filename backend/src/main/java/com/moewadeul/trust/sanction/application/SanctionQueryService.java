package com.moewadeul.trust.sanction.application;

import com.moewadeul.common.module.ModuleApi;
import com.moewadeul.trust.sanction.domain.SanctionRepository;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@ModuleApi
public class SanctionQueryService {

    private final SanctionRepository sanctionRepository;
    private final Clock clock;

    @Transactional(readOnly = true)
    public boolean hasActiveSuspension(long memberId) {
        return sanctionRepository.existsActiveSuspension(memberId, clock.instant());
    }
}
