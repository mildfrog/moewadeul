package com.moewadeul.program.enrollment.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.program.catalog.domain.Program;
import com.moewadeul.program.enrollment.domain.ExpiryTarget;
import com.moewadeul.program.enrollment.infrastructure.ProgramPaymentExpiryMapper;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.transaction.PlatformTransactionManager;

class ProgramPaymentExpiryServiceTest {

    private final ProgramPaymentExpiryMapper mapper = mock(ProgramPaymentExpiryMapper.class);
    private final ProgramPaymentExpiryWriter expiryWriter = mock(ProgramPaymentExpiryWriter.class);
    private final ProgramPaymentExpiryService service = new ProgramPaymentExpiryService(
            mapper,
            expiryWriter,
            mock(ProgramSeatReleaseRecorder.class),
            mock(PlatformTransactionManager.class),
            MutableClock.atDefaultInstant());

    @Test
    @DisplayName("[NFR-09][PG-05] 신청 하나가 예외로 실패해도 나머지는 계속 처리하고, 예외로 실패한 수만 failed에 센다")
    void countsOnlyFailuresThatThrew() {
        // given
        ExpiryTarget lockTimeout = new ExpiryTarget(1L, 10L, 100L);
        ExpiryTarget alreadyPaid = new ExpiryTarget(2L, 20L, 100L);
        ExpiryTarget due = new ExpiryTarget(3L, 30L, 100L);
        when(mapper.selectDueTargets(any(), eq(0L), anyInt())).thenReturn(List.of(lockTimeout, alreadyPaid, due));
        when(expiryWriter.expire(eq(lockTimeout), any()))
                .thenThrow(new CannotAcquireLockException("Lock wait timeout"));
        when(expiryWriter.expire(eq(alreadyPaid), any())).thenReturn(Optional.empty());
        when(expiryWriter.expire(eq(due), any())).thenReturn(Optional.of(mock(Program.class)));

        // when
        ProgramPaymentExpiryService.Result result = service.run();

        // then
        assertThat(result).isEqualTo(new ProgramPaymentExpiryService.Result(1, 1));
    }
}
