package com.moewadeul.basecamp.membership.application;

import com.moewadeul.basecamp.lifecycle.domain.Basecamp;
import com.moewadeul.basecamp.lifecycle.domain.BasecampApplication;
import com.moewadeul.basecamp.lifecycle.domain.BasecampRepository;
import com.moewadeul.basecamp.query.application.JoinEligibilityChecker;
import com.moewadeul.basecamp.query.domain.JoinEligibilityPolicy;
import com.moewadeul.basecamp.query.domain.JoinEligibilityPolicy.Applicant;
import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.CommonErrorCode;
import com.moewadeul.outbox.event.application.OutboxEventRecorder;
import com.moewadeul.spot.place.application.ActiveSpotChecker;
import com.moewadeul.trust.profile.application.TrustSummaryService;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BasecampApplyService {

    private final BasecampRepository basecampRepository;
    private final JoinEligibilityChecker joinEligibilityChecker;
    private final TrustSummaryService trustSummaryService;
    private final ActiveSpotChecker activeSpotChecker;
    private final OutboxEventRecorder outboxEventRecorder;
    private final Clock clock;

    @Transactional
    public BasecampApplyResult apply(BasecampApplyCommand command) {
        // 베이스캠프 행의 잠금이 이 트랜잭션의 첫 조회여야 한다. MySQL의 반복 가능한 읽기에서는 잠그지 않는 조회가 먼저 일어나면
        // 그 시점에 읽기 스냅숏이 정해져서, 잠금을 얻은 뒤에도 먼저 끝난 다른 트랜잭션이 커밋한 신청이 보이지 않는다.
        Basecamp basecamp =
                basecampRepository.findByIdForUpdate(command.basecampId()).orElseThrow(BusinessException::notFound);
        activeSpotChecker.requireActive(basecamp.getSpotId());
        trustSummaryService.requireLevel(command.memberId(), JoinEligibilityPolicy.BASE_TRUST_LEVEL);
        Applicant applicant = joinEligibilityChecker.applicantOf(command.memberId());
        basecamp.checkApplicable(command.memberId());
        joinEligibilityChecker.requireEligible(basecamp, applicant, command.memberId());

        BasecampApplication application = submit(basecamp, command);
        // 베이스캠프는 이미 영속 상태라 flush만 하면 새 신청이 저장되고 ID가 채워진다.
        // saveAndFlush를 쓰면 JPA가 병합하면서 새 신청을 복사본으로 저장해서, 돌려받은 객체에 ID가 없다.
        basecampRepository.flush();
        outboxEventRecorder.recordAll(basecamp.pullEvents());
        return new BasecampApplyResult(application.getId(), application.getStatus());
    }

    private BasecampApplication submit(Basecamp basecamp, BasecampApplyCommand command) {
        try {
            return basecamp.apply(command.memberId(), command.message(), clock.instant());
        } catch (IllegalArgumentException e) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT, e.getMessage());
        }
    }
}
