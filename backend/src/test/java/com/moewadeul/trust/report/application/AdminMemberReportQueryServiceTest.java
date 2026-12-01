package com.moewadeul.trust.report.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.CommonErrorCode;
import com.moewadeul.trust.report.infrastructure.AdminMemberReportMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AdminMemberReportQueryServiceTest {

    @ParameterizedTest
    @ValueSource(strings = {"PENDING", "received", ""})
    @DisplayName("관리자 회원 신고 목록은 알 수 없는 status를 INVALID_INPUT으로 거절한다")
    void adminMemberReportListRejectsUnknownStatus(String status) {
        AdminMemberReportQueryService service = new AdminMemberReportQueryService(mock(AdminMemberReportMapper.class));

        assertThatThrownBy(() -> service.list(status, null, 0, 20))
                .satisfies(e -> assertInvalidInput(e, "알 수 없는 신고 상태예요."));
    }

    @Test
    @DisplayName("관리자 회원 신고 목록은 status를 생략하면 상태 조건 없이 조회한다")
    void adminMemberReportListWithoutStatusHasNoFilter() {
        AdminMemberReportMapper mapper = mock(AdminMemberReportMapper.class);

        new AdminMemberReportQueryService(mapper).list(null, null, 0, 20);

        verify(mapper).selectList(null, null, 0L, 21);
    }

    private static void assertInvalidInput(Throwable thrown, String message) {
        assertThat(thrown).isInstanceOfSatisfying(BusinessException.class, e -> {
            assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.INVALID_INPUT);
            assertThat(e.getMessage()).isEqualTo(message);
        });
    }
}
