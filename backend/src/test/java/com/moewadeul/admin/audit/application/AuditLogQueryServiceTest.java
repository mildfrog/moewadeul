package com.moewadeul.admin.audit.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.moewadeul.admin.audit.domain.AdminAuditTargetType;
import com.moewadeul.admin.audit.infrastructure.AdminAuditLogMapper;
import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.CommonErrorCode;
import com.moewadeul.common.error.EnumParser;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;

class AuditLogQueryServiceTest {

    @ParameterizedTest
    @ValueSource(strings = {"UNKNOWN", "sanction", ""})
    @DisplayName("[F-21] 감사 로그 조회는 모르는 targetType을 빈 페이지가 아니라 INVALID_INPUT으로 거절한다")
    void auditLogsRejectUnknownTargetType(String targetType) {
        AdminAuditLogMapper mapper = mock(AdminAuditLogMapper.class);
        AuditLogQueryService service =
                new AuditLogQueryService(mapper, JsonMapper.builder().build());

        assertThatThrownBy(() -> service.findLogs(null, targetType, null, null, 0, 20))
                .satisfies(e -> assertInvalidInput(
                        e, "대상 종류는 " + EnumParser.names(AdminAuditTargetType.class) + " 중 하나여야 해요."));
        verifyNoInteractions(mapper);
    }

    @Test
    @DisplayName("[F-21] 감사 로그 조회는 targetType 이름을 enum으로 바꿔 매퍼에 넘긴다")
    void auditLogsPassTargetTypeToMapper() {
        AdminAuditLogMapper mapper = mock(AdminAuditLogMapper.class);
        AuditLogQueryService service =
                new AuditLogQueryService(mapper, JsonMapper.builder().build());

        service.findLogs(null, "COMMUNITY_POST", null, null, 0, 20);

        verify(mapper).selectLogs(null, AdminAuditTargetType.COMMUNITY_POST, null, null, 0L, 21);
    }

    private static void assertInvalidInput(Throwable thrown, String message) {
        assertThat(thrown).isInstanceOfSatisfying(BusinessException.class, e -> {
            assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.INVALID_INPUT);
            assertThat(e.getMessage()).isEqualTo(message);
        });
    }
}
