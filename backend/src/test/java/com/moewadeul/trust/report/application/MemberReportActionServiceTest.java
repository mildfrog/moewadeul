package com.moewadeul.trust.report.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.moewadeul.admin.audit.application.AdminAuditRecorder;
import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.CommonErrorCode;
import com.moewadeul.member.account.application.MemberSessionCleanup;
import com.moewadeul.outbox.event.application.OutboxEventRecorder;
import com.moewadeul.trust.companion.domain.CompanionReviewRepository;
import com.moewadeul.trust.report.domain.MemberReport;
import com.moewadeul.trust.report.domain.MemberReportRepository;
import com.moewadeul.trust.sanction.application.SanctionConfirmWriter;
import com.moewadeul.trust.sanction.domain.SanctionRepository;
import com.moewadeul.trust.sanction.domain.SanctionType;
import java.time.Clock;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class MemberReportActionServiceTest {

    private final MemberReportRepository memberReportRepository = mock(MemberReportRepository.class);
    private final MemberReportActionService service = new MemberReportActionService(
            memberReportRepository,
            mock(CompanionReviewRepository.class),
            mock(SanctionRepository.class),
            mock(SanctionConfirmWriter.class),
            mock(OutboxEventRecorder.class),
            mock(AdminAuditRecorder.class),
            mock(MemberSessionCleanup.class),
            new TransactionTemplate(mock(PlatformTransactionManager.class)),
            Clock.systemUTC());

    @Test
    @DisplayName("회원 신고 처리는 관리자가 내릴 수 없는 제재 종류를 INVALID_INPUT으로 거절한다")
    void rejectsUnassignableSanction() {
        assertThatThrownBy(() -> service.act(
                        new MemberReportActionCommand(1L, 2L, SanctionType.TEMPORARY_72H, null, false, null)))
                .isInstanceOfSatisfying(BusinessException.class, e -> {
                    assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.INVALID_INPUT);
                    assertThat(e.getMessage()).isEqualTo("관리자가 내릴 수 없는 제재 종류예요.");
                });
    }

    @Test
    @DisplayName("회원 신고 처리는 제재 종류가 null이면 제재 종류 검사를 넘기고 트랜잭션 안에서 신고를 잠가 읽는다")
    void allowsNullSanction() {
        when(memberReportRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(mock(MemberReport.class)));
        MemberReportActionCommand command = new MemberReportActionCommand(1L, 2L, null, null, false, null);

        assertThatThrownBy(() -> service.act(command))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getMessage()).isEqualTo("제재를 내리거나 후기를 숨기는 요청이 하나는 있어야 해요."));
        verify(memberReportRepository).findByIdForUpdate(1L);
    }
}
