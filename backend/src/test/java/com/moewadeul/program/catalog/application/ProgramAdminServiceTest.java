package com.moewadeul.program.catalog.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.moewadeul.common.audit.AdminAuditRecorder;
import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.CommonErrorCode;
import com.moewadeul.common.outbox.OutboxEventRecorder;
import com.moewadeul.idempotency.execution.application.IdempotencyExecutor;
import com.moewadeul.program.catalog.domain.Program;
import com.moewadeul.program.catalog.domain.ProgramRepository;
import com.moewadeul.program.catalog.infrastructure.ProgramQueryMapper;
import com.moewadeul.program.enrollment.application.ProgramSeatReleaseRecorder;
import com.moewadeul.program.enrollment.domain.PaymentRepository;
import com.moewadeul.program.enrollment.domain.ProgramApplicationRepository;
import com.moewadeul.program.enrollment.domain.ProgramApplicationStatus;
import com.moewadeul.spot.place.application.ActiveSpotChecker;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ProgramAdminServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-10-01T00:00:00Z"), ZoneOffset.UTC);

    @ParameterizedTest
    @ValueSource(strings = {"PENDING", "confirmed", ""})
    @DisplayName("행사 신청자 목록은 알 수 없는 신청 상태를 INVALID_INPUT으로 거절한다")
    void programApplicantsRejectsUnknownStatus(String status) {
        ProgramAdminService service = programAdminService(mock(ProgramQueryMapper.class));

        assertThatThrownBy(() -> service.applications(1L, new ProgramApplicantQuery(status, 0, 20)))
                .satisfies(e -> assertInvalidInput(e, "status: 신청 상태가 맞지 않아요."));
    }

    @Test
    @DisplayName("행사 신청자 목록은 status를 생략하면 상태 조건 없이, 허용 값이면 그 상태로 조회한다")
    void programApplicantsMapsStatus() {
        ProgramQueryMapper mapper = mock(ProgramQueryMapper.class);
        ProgramAdminService service = programAdminService(mapper);

        service.applications(1L, new ProgramApplicantQuery(null, 0, 20));
        service.applications(1L, new ProgramApplicantQuery("CONFIRMED", 0, 20));

        verify(mapper).selectApplicants(1L, null, 0L, 21);
        verify(mapper).selectApplicants(1L, ProgramApplicationStatus.CONFIRMED, 0L, 21);
    }

    private static ProgramAdminService programAdminService(ProgramQueryMapper mapper) {
        ProgramRepository programRepository = mock(ProgramRepository.class);
        when(programRepository.findById(1L)).thenReturn(Optional.of(mock(Program.class)));
        return new ProgramAdminService(
                programRepository,
                mock(ProgramApplicationRepository.class),
                mock(PaymentRepository.class),
                mapper,
                mock(ProgramQueryService.class),
                mock(ActiveSpotChecker.class),
                mock(AdminAuditRecorder.class),
                mock(OutboxEventRecorder.class),
                mock(ProgramSeatReleaseRecorder.class),
                mock(IdempotencyExecutor.class),
                CLOCK);
    }

    private static void assertInvalidInput(Throwable thrown, String message) {
        assertThat(thrown).isInstanceOfSatisfying(BusinessException.class, e -> {
            assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.INVALID_INPUT);
            assertThat(e.getMessage()).isEqualTo(message);
        });
    }
}
