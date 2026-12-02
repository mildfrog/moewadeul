package com.moewadeul.trust.sanction.application;

import com.moewadeul.member.account.application.MemberSuspensionService;
import com.moewadeul.member.account.domain.LockedMember;
import com.moewadeul.trust.sanction.domain.Sanction;
import com.moewadeul.trust.sanction.domain.SanctionRepository;
import com.moewadeul.trust.sanction.domain.SanctionType;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SuspensionResyncer {

    private final SanctionRepository sanctionRepository;
    private final MemberSuspensionService memberSuspensionService;
    private final Clock clock;

    public void resync(LockedMember member) {
        Instant now = clock.instant();
        List<Sanction> active = sanctionRepository.findActiveSuspensions(member.id());
        boolean permanent = active.stream().anyMatch(sanction -> sanction.getType() == SanctionType.PERMANENT);
        Instant latestEnd = active.stream()
                .map(Sanction::getEndsAt)
                .filter(Objects::nonNull)
                .filter(endsAt -> endsAt.isAfter(now))
                .max(Comparator.naturalOrder())
                .orElse(null);
        memberSuspensionService.resyncSuspension(member, permanent, latestEnd);
    }
}
