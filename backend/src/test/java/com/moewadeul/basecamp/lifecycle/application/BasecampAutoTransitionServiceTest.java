package com.moewadeul.basecamp.lifecycle.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.moewadeul.basecamp.lifecycle.domain.Basecamp;
import com.moewadeul.basecamp.lifecycle.domain.BasecampRepository;
import com.moewadeul.basecamp.lifecycle.infrastructure.BasecampAutoTransitionMapper;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.outbox.event.application.OutboxEventRecorder;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class BasecampAutoTransitionServiceTest {

    private final BasecampAutoTransitionMapper mapper = mock(BasecampAutoTransitionMapper.class);
    private final BasecampRepository basecampRepository = mock(BasecampRepository.class);
    private final BasecampAutoTransitionService service = new BasecampAutoTransitionService(
            mapper,
            basecampRepository,
            mock(OutboxEventRecorder.class),
            new TransactionTemplate(mock(PlatformTransactionManager.class)),
            MutableClock.atDefaultInstant());

    @Test
    @DisplayName("[NFR-09][BC-10] 베이스캠프 하나가 예외로 실패해도 나머지는 계속 처리하고, 예외로 실패한 수만 failed에 센다")
    void countsOnlyFailuresThatThrew() {
        // given
        when(mapper.selectDueForDepartureIds(any(), eq(0L), anyInt())).thenReturn(List.of(1L, 2L, 3L));
        when(basecampRepository.findByIdForUpdate(1L))
                .thenThrow(new CannotAcquireLockException("Lock wait timeout exceeded"));
        lockReturns(2L, departingDayBefore(false));
        lockReturns(3L, departingDayBefore(true));

        // when
        BasecampAutoTransitionService.Result result = service.run();

        // then
        assertThat(result).isEqualTo(new BasecampAutoTransitionService.Result(0, 1, 1));
    }

    @Test
    @DisplayName("[NFR-09][BC-10] 완료 처리가 예외로 실패해도 출발 전날 처리는 이어서 하고, 두 단계의 실패 수를 합친다")
    void sumsFailuresOfBothSteps() {
        // given
        when(mapper.selectDueForCompletionIds(any(), eq(0L), anyInt())).thenReturn(List.of(1L));
        when(mapper.selectDueForDepartureIds(any(), eq(0L), anyInt())).thenReturn(List.of(2L, 3L));
        when(basecampRepository.findByIdForUpdate(1L)).thenThrow(new IllegalStateException("DB 오류"));
        when(basecampRepository.findByIdForUpdate(2L)).thenThrow(new IllegalStateException("DB 오류"));
        lockReturns(3L, departingDayBefore(true));

        // when
        BasecampAutoTransitionService.Result result = service.run();

        // then
        assertThat(result).isEqualTo(new BasecampAutoTransitionService.Result(0, 1, 2));
    }

    private void lockReturns(long basecampId, Basecamp basecamp) {
        when(basecampRepository.findByIdForUpdate(basecampId)).thenReturn(Optional.of(basecamp));
    }

    private static Basecamp departingDayBefore(boolean transitioned) {
        Basecamp basecamp = mock(Basecamp.class);
        when(basecamp.departDayBefore(any())).thenReturn(transitioned);
        return basecamp;
    }
}
