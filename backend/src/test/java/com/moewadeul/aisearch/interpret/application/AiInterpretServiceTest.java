package com.moewadeul.aisearch.interpret.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.moewadeul.aisearch.interpret.domain.AiSearchErrorCode;
import com.moewadeul.aisearch.interpret.domain.AiSearchProperties;
import com.moewadeul.aisearch.interpret.domain.SpotQueryInterpreter;
import com.moewadeul.aisearch.interpret.domain.TokenTotals;
import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.external.ExternalApiMetrics;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.math.BigDecimal;
import java.time.Clock;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.resilience.InvocationRejectedException;

class AiInterpretServiceTest {

    @Test
    @DisplayName("[F-27][NFR-05] OpenAI 동시 호출 한도에 닿아 거부되면 503 AI_SEARCH_UNAVAILABLE이고, 실패 요청과 거부한 수를 지표에 남긴다")
    void rejectedAtConcurrencyLimitIsUnavailable() {
        // given
        MeterRegistry meterRegistry = new SimpleMeterRegistry();
        SpotQueryInterpreter interpreter = mock(SpotQueryInterpreter.class);
        when(interpreter.interpret(any()))
                .thenThrow(new InvocationRejectedException("Concurrency limit reached", interpreter));
        AiSearchUsageRecorder usageRecorder = mock(AiSearchUsageRecorder.class);
        when(usageRecorder.sumTokens(any())).thenReturn(new TokenTotals(0, 0));
        AiInterpretService service = new AiInterpretService(
                interpreter,
                usageRecorder,
                new AiSearchProperties(BigDecimal.ONE, new BigDecimal("0.40"), new BigDecimal("1.60")),
                meterRegistry,
                new ExternalApiMetrics(meterRegistry),
                Clock.systemUTC());

        // when
        BusinessException e = catchThrowableOfType(BusinessException.class, () -> service.interpret(1L, "물가 야영지"));

        // then
        assertThat(e.getErrorCode()).isEqualTo(AiSearchErrorCode.AI_SEARCH_UNAVAILABLE);
        assertThat(meterRegistry
                        .get("moewadeul.aisearch.requests")
                        .tag("outcome", "failed")
                        .counter()
                        .count())
                .isEqualTo(1.0);
        assertThat(meterRegistry
                        .get("moewadeul.external.api.rejected")
                        .tag("api", "openai")
                        .counter()
                        .count())
                .isEqualTo(1.0);
    }
}
