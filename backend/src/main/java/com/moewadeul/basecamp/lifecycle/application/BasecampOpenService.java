package com.moewadeul.basecamp.lifecycle.application;

import com.moewadeul.basecamp.lifecycle.domain.Basecamp;
import com.moewadeul.basecamp.lifecycle.domain.BasecampDetails;
import com.moewadeul.basecamp.lifecycle.domain.BasecampErrorCode;
import com.moewadeul.basecamp.lifecycle.domain.BasecampOpenPolicy;
import com.moewadeul.basecamp.lifecycle.domain.BasecampRepository;
import com.moewadeul.basecamp.lifecycle.domain.Capacity;
import com.moewadeul.basecamp.lifecycle.domain.JoinCondition;
import com.moewadeul.basecamp.lifecycle.infrastructure.BasecampLockMapper;
import com.moewadeul.basecamp.lifecycle.infrastructure.BasecampScheduleMapper;
import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.CommonErrorCode;
import com.moewadeul.common.schedule.CampingSchedule;
import com.moewadeul.spot.place.application.ActiveSpotChecker;
import com.moewadeul.trust.profile.application.TrustSummaryService;
import com.moewadeul.trust.profile.domain.TrustDetail;
import com.moewadeul.trust.sanction.application.SanctionQueryService;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BasecampOpenService {

    private final TrustSummaryService trustSummaryService;
    private final SanctionQueryService sanctionQueryService;
    private final ActiveSpotChecker activeSpotChecker;
    private final BasecampRepository basecampRepository;
    private final BasecampLockMapper basecampLockMapper;
    private final BasecampScheduleMapper basecampScheduleMapper;
    private final Clock clock;

    @Transactional
    public BasecampOpenResult open(long leaderId, BasecampOpenCommand command) {
        // 잠금이 트랜잭션의 첫 쿼리여야 한다. 그래야 아래 개수 조회가 잠금을 얻은 뒤의 스냅숏을 읽어서, 먼저 끝난 요청이 연 베이스캠프가 보인다.
        basecampLockMapper.lockMember(leaderId);
        Instant now = clock.instant();
        Capacity capacity = Capacity.of(command.capacity());
        trustSummaryService.requireLevel(leaderId, BasecampOpenPolicy.MIN_TRUST_LEVEL);
        TrustDetail trust = trustSummaryService.detail(leaderId);
        requireNotSuspended(leaderId);
        JoinCondition joinCondition = command.joinCondition() == null
                ? JoinCondition.none()
                : command.joinCondition().toJoinCondition(trust);
        requireNotWarningSpot(command.spotId());
        BasecampOpenPolicy.requireUnderOpenLimit(
                basecampRepository.countByLeaderIdAndStatusIn(leaderId, BasecampOpenPolicy.OPEN_COUNTED_STATUSES));

        BasecampDetails details = new BasecampDetails(
                command.title(),
                command.description(),
                command.startDate(),
                command.endDate(),
                capacity,
                joinCondition);
        Basecamp opened = open(leaderId, command.spotId(), details, now);
        BasecampOpenPolicy.requireNoDateConflict(
                new CampingSchedule(command.startDate(), command.endDate()),
                basecampScheduleMapper.selectInProgressSchedules(leaderId));
        Basecamp basecamp = basecampRepository.saveAndFlush(opened);
        return new BasecampOpenResult(basecamp.getId(), basecamp.getStatus());
    }

    private void requireNotSuspended(long leaderId) {
        if (sanctionQueryService.hasActiveSuspension(leaderId)) {
            throw new BusinessException(CommonErrorCode.ACCESS_DENIED);
        }
    }

    private void requireNotWarningSpot(long spotId) {
        if (activeSpotChecker.isWarningBakji(spotId)) {
            throw new BusinessException(BasecampErrorCode.BASECAMP_WARNING_SPOT);
        }
    }

    private static Basecamp open(long leaderId, long spotId, BasecampDetails details, Instant now) {
        try {
            return Basecamp.open(leaderId, spotId, details, now);
        } catch (IllegalArgumentException e) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT, e.getMessage());
        }
    }
}
