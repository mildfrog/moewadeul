package com.moewadeul.spot.bakji.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.CommonErrorCode;
import com.moewadeul.moderation.review.application.ReportQueue;
import com.moewadeul.spot.bakji.domain.BakjiConfirmationRepository;
import com.moewadeul.spot.bakji.domain.BakjiReportRepository;
import com.moewadeul.spot.place.domain.Spot;
import com.moewadeul.spot.place.domain.SpotRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class BakjiFeedbackServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-10-01T00:00:00Z"), ZoneOffset.UTC);
    private static final String BAKJI_REASON_MESSAGE = "신고 사유는 ILLEGAL_AREA, CLOSED, FALSE_INFO 중 하나여야 해요.";

    @ParameterizedTest
    @ValueSource(strings = {"", "spam", "UNKNOWN"})
    @DisplayName("박지 문제 신고는 허용하지 않는 사유와 null을 허용 목록을 담은 INVALID_INPUT으로 거절한다")
    void bakjiReportRejectsUnknownReason(String reason) {
        SpotRepository spotRepository = mock(SpotRepository.class);
        Spot spot = mock(Spot.class);
        when(spot.isActiveBakji()).thenReturn(true);
        when(spotRepository.findById(5L)).thenReturn(Optional.of(spot));
        BakjiFeedbackService service = new BakjiFeedbackService(
                spotRepository,
                mock(BakjiConfirmationRepository.class),
                mock(BakjiReportRepository.class),
                mock(ReportQueue.class),
                CLOCK);

        assertThatThrownBy(() -> service.reportProblem(1L, 5L, new BakjiProblemReportCommand(reason, null)))
                .satisfies(e -> assertInvalidInput(e, BAKJI_REASON_MESSAGE));
        assertThatThrownBy(() -> service.reportProblem(1L, 5L, new BakjiProblemReportCommand(null, null)))
                .satisfies(e -> assertInvalidInput(e, BAKJI_REASON_MESSAGE));
    }

    private static void assertInvalidInput(Throwable thrown, String message) {
        assertThat(thrown).isInstanceOfSatisfying(BusinessException.class, e -> {
            assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.INVALID_INPUT);
            assertThat(e.getMessage()).isEqualTo(message);
        });
    }
}
