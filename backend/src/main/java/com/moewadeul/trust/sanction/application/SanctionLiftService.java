package com.moewadeul.trust.sanction.application;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.transaction.OutsideTransaction;
import com.moewadeul.trust.sanction.domain.SanctionLiftReason;
import com.moewadeul.trust.sanction.domain.SanctionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SanctionLiftService {

    private final SanctionRepository sanctionRepository;
    private final SanctionLiftApplier sanctionLiftApplier;

    public SanctionLiftResult lift(long sanctionId, SanctionLiftReason reason, long adminId) {
        OutsideTransaction.require("해제 트랜잭션의 읽기 스냅숏이 회원 잠금 뒤에 정해져야 남은 정지를 빠짐없이 읽습니다.");
        long memberId = sanctionRepository.findMemberIdById(sanctionId).orElseThrow(BusinessException::notFound);
        return sanctionLiftApplier.apply(memberId, sanctionId, reason, adminId);
    }
}
