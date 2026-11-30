package com.moewadeul.common.testsupport;

import static com.moewadeul.common.testsupport.RowInserts.insertReturningId;
import static com.moewadeul.common.testsupport.RowInserts.utc;

import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;

public class NotificationRowFixture {

    private static final String INSERT =
            "INSERT INTO notification (member_id, type, title, body, link, dedup_key, read_at, email_status,"
                    + " email_bulk, email_attempt_count, email_sent_at, created_at)"
                    + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, COALESCE(?, UTC_TIMESTAMP(6)))";

    private final JdbcTemplate jdbc;

    public NotificationRowFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public static NewNotification aNotification(long memberId) {
        return new NewNotification(memberId);
    }

    public long insert(NewNotification notification) {
        return insertReturningId(jdbc, INSERT, notification.args());
    }

    public void insertAll(List<NewNotification> notifications) {
        jdbc.batchUpdate(
                INSERT, notifications.stream().map(NewNotification::args).toList());
    }

    public static final class NewNotification {

        private final long memberId;
        private String type = "BASECAMP_APPROVED";
        private String title = "합류 승인";
        private String body = "승인됐습니다.";
        private String link = "/basecamps/1";
        private String dedupKey = "dedup-" + TestSequence.next();
        private Instant readAt;
        private String emailStatus = "SKIPPED";
        private boolean emailBulk;
        private int emailAttemptCount;
        private Instant emailSentAt;
        private Instant createdAt;

        private NewNotification(long memberId) {
            this.memberId = memberId;
        }

        public NewNotification type(String type) {
            this.type = type;
            return this;
        }

        public NewNotification title(String title) {
            this.title = title;
            return this;
        }

        public NewNotification body(String body) {
            this.body = body;
            return this;
        }

        public NewNotification link(String link) {
            this.link = link;
            return this;
        }

        public NewNotification dedupKey(String dedupKey) {
            this.dedupKey = dedupKey;
            return this;
        }

        public NewNotification readAt(Instant readAt) {
            this.readAt = readAt;
            return this;
        }

        public NewNotification emailStatus(String emailStatus) {
            this.emailStatus = emailStatus;
            return this;
        }

        public NewNotification emailBulk(boolean emailBulk) {
            this.emailBulk = emailBulk;
            return this;
        }

        public NewNotification emailAttemptCount(int emailAttemptCount) {
            this.emailAttemptCount = emailAttemptCount;
            return this;
        }

        public NewNotification emailSentAt(Instant emailSentAt) {
            this.emailSentAt = emailSentAt;
            return this;
        }

        public NewNotification createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        private Object[] args() {
            return new Object[] {
                memberId,
                type,
                title,
                body,
                link,
                dedupKey,
                utc(readAt),
                emailStatus,
                emailBulk,
                emailAttemptCount,
                utc(emailSentAt),
                utc(createdAt)
            };
        }
    }
}
