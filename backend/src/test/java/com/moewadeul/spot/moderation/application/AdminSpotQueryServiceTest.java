package com.moewadeul.spot.moderation.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.CommonErrorCode;
import com.moewadeul.spot.moderation.infrastructure.AdminSpotMapper;
import com.moewadeul.spot.place.domain.SpotStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AdminSpotQueryServiceTest {

    private static final String ADMIN_STATUS_MESSAGE = "status는 PENDING_REVIEW 또는 HIDDEN이어야 해요.";

    @ParameterizedTest
    @ValueSource(strings = {"ACTIVE", "DELETED", "hidden", ""})
    @DisplayName("[F-21] 관리자 장소 목록은 PENDING_REVIEW와 HIDDEN 밖의 status를 INVALID_INPUT으로 거절한다")
    void adminSpotListRejectsOtherStatus(String status) {
        AdminSpotQueryService service = new AdminSpotQueryService(mock(AdminSpotMapper.class));

        assertThatThrownBy(() -> service.list(status, 0, 20))
                .satisfies(e -> assertInvalidInput(e, ADMIN_STATUS_MESSAGE));
    }

    @Test
    @DisplayName("[F-21] 관리자 장소 목록은 status를 생략하면 PENDING_REVIEW로, HIDDEN이면 HIDDEN으로 조회한다")
    void adminSpotListDefaultsToPendingReview() {
        AdminSpotMapper mapper = mock(AdminSpotMapper.class);
        AdminSpotQueryService service = new AdminSpotQueryService(mapper);

        service.list(null, 0, 20);
        service.list("HIDDEN", 0, 20);

        verify(mapper).selectPage(SpotStatus.PENDING_REVIEW, 0L, 21);
        verify(mapper).selectPage(SpotStatus.HIDDEN, 0L, 21);
    }

    private static void assertInvalidInput(Throwable thrown, String message) {
        assertThat(thrown).isInstanceOfSatisfying(BusinessException.class, e -> {
            assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.INVALID_INPUT);
            assertThat(e.getMessage()).isEqualTo(message);
        });
    }
}
