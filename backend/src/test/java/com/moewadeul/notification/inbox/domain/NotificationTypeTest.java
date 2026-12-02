package com.moewadeul.notification.inbox.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.moewadeul.notification.event.domain.NotificationEventTypes;
import java.util.Arrays;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class NotificationTypeTest {

    @Test
    @DisplayName("[F-20] 응답에 내리는 알림 종류 enum은 메일 수신 설정 대상 이벤트와 같다")
    void namesMatchEmailConfigurableEvents() {
        assertThat(Arrays.stream(NotificationType.values()).map(Enum::name))
                .containsExactlyInAnyOrderElementsOf(NotificationEventTypes.EMAIL_CONFIGURABLE);
    }
}
