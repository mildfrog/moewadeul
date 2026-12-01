package com.moewadeul.trust.report.application;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.CommonErrorCode;
import com.moewadeul.common.transaction.OutsideTransaction;
import com.moewadeul.member.account.application.MemberSessionCleanup;
import com.moewadeul.trust.sanction.domain.SanctionType;
import java.util.EnumSet;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class MemberReportActionService {

    private static final Set<SanctionType> ADMIN_SANCTION_TYPES =
            EnumSet.complementOf(EnumSet.of(SanctionType.TEMPORARY_72H));
    private static final String SANCTION_TYPE_MESSAGE = "관리자가 내릴 수 없는 제재 종류예요.";

    private final MemberReportActionApplier memberReportActionApplier;
    private final MemberSessionCleanup memberSessionCleanup;

    public MemberReportActionResult act(MemberReportActionCommand command) {
        OutsideTransaction.require("제재·신고 처리가 커밋된 뒤에 세션을 지워야 하고, 세션 삭제는 트랜잭션 안에서 부르면 커넥션을 하나 더 잡는다.");
        requireAssignable(command);
        MemberReportActionResult result = memberReportActionApplier.apply(command);
        if (result.suspended()) {
            memberSessionCleanup.invalidateAfterCommit(result.targetMemberId());
        }
        log.info(
                "member report actioned reportId={} adminId={} sanctionId={}",
                result.reportId(),
                command.adminId(),
                result.sanctionId());
        return result;
    }

    private static void requireAssignable(MemberReportActionCommand command) {
        if (command.sanctionType() != null && !ADMIN_SANCTION_TYPES.contains(command.sanctionType())) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT, SANCTION_TYPE_MESSAGE);
        }
    }
}
