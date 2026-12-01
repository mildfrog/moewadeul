package com.moewadeul.notification.event.domain;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class NotificationMailPropertiesTest {

    @Test
    @DisplayName("알림 메일 재시도 설정이 잘못되면 moewadeul.notification.mail 접두어를 붙여 거부한다")
    void rejectsNotificationMailRetrySettingsWithPrefix() {
        assertThatThrownBy(() -> new NotificationMailProperties(
                        true,
                        Duration.ofSeconds(1),
                        20,
                        Duration.ofMinutes(10),
                        Duration.ofSeconds(30),
                        Duration.ofMinutes(10),
                        0,
                        Duration.ofDays(1)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("moewadeul.notification.mail.maxAttempts must be positive");
    }

    @Test
    @DisplayName("일시 실패 재시도 기간이 0이거나 음수이면 접두어를 붙여 거부한다")
    void rejectsNonPositiveTransientRetryWindow() {
        assertThatThrownBy(() -> new NotificationMailProperties(
                        true,
                        Duration.ofSeconds(1),
                        20,
                        Duration.ofMinutes(10),
                        Duration.ofSeconds(30),
                        Duration.ofMinutes(10),
                        10,
                        Duration.ofDays(-1)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("moewadeul.notification.mail.transientRetryWindow must be positive");
    }
}
