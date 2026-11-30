package com.moewadeul.common.testsupport;

import org.springframework.jdbc.core.JdbcTemplate;

public class NotificationSettingRowFixture {

    private static final String INSERT =
            "INSERT INTO notification_setting (member_id, type, email_enabled) VALUES (?, ?, ?)";

    private final JdbcTemplate jdbc;

    public NotificationSettingRowFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public static NewNotificationSetting aNotificationSetting(long memberId, String type) {
        return new NewNotificationSetting(memberId, type);
    }

    public void insert(NewNotificationSetting setting) {
        jdbc.update(INSERT, setting.memberId, setting.type, setting.emailEnabled);
    }

    public static final class NewNotificationSetting {

        private final long memberId;
        private final String type;
        private boolean emailEnabled = true;

        private NewNotificationSetting(long memberId, String type) {
            this.memberId = memberId;
            this.type = type;
        }

        public NewNotificationSetting emailEnabled(boolean emailEnabled) {
            this.emailEnabled = emailEnabled;
            return this;
        }
    }
}
