package com.moewadeul.trust.sanction.application;

import com.moewadeul.member.account.application.MemberSuspensionService;
import com.moewadeul.trust.sanction.infrastructure.SanctionExpiryMapper;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
class SanctionExpiryService {

    private final SanctionExpiryMapper sanctionExpiryMapper;
    private final MemberSuspensionService memberSuspensionService;
    private final Clock clock;

    public Result run() {
        Instant now = clock.instant();
        int expiredSanctions = sanctionExpiryMapper.expireEnded(now);
        int releasedMembers = memberSuspensionService.releaseExpired(now);
        log.info("sanction expiry expiredSanctions={} releasedMembers={}", expiredSanctions, releasedMembers);
        return new Result(expiredSanctions, releasedMembers);
    }

    public record Result(int expiredSanctions, int releasedMembers) {}
}
