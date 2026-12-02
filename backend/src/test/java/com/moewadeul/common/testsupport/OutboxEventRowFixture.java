package com.moewadeul.common.testsupport;

import static com.moewadeul.common.testsupport.RowInserts.insertReturningId;
import static com.moewadeul.common.testsupport.RowInserts.utc;

import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;

public class OutboxEventRowFixture {

    private static final String INSERT =
            "INSERT INTO outbox_event (event_type, subscriber, lane, aggregate_type, aggregate_id, payload, status,"
                    + " attempt_count, published_at, locked_until, created_at, updated_at)"
                    + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, COALESCE(?, NOW(6)), COALESCE(?, NOW(6)))";

    private final JdbcTemplate jdbc;

    public OutboxEventRowFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public static NewOutboxEvent anOutboxEvent() {
        return new NewOutboxEvent();
    }

    public long insert(NewOutboxEvent event) {
        return insertReturningId(jdbc, INSERT, event.args());
    }

    public void insertAll(List<NewOutboxEvent> events) {
        jdbc.batchUpdate(INSERT, events.stream().map(NewOutboxEvent::args).toList());
    }

    public static final class NewOutboxEvent {

        private String eventType = "TEST_EVENT";
        private String subscriber = "outbox";
        private String lane = "DEFAULT";
        private String aggregateType = "TEST";
        private long aggregateId = 1;
        private String payload = "{}";
        private String status = "PENDING";
        private int attemptCount;
        private Instant publishedAt;
        private Instant lockedUntil;
        private Instant createdAt;

        private NewOutboxEvent() {}

        public NewOutboxEvent eventType(String eventType) {
            this.eventType = eventType;
            return this;
        }

        public NewOutboxEvent subscriber(String subscriber) {
            this.subscriber = subscriber;
            return this;
        }

        public NewOutboxEvent lane(String lane) {
            this.lane = lane;
            return this;
        }

        public NewOutboxEvent aggregateType(String aggregateType) {
            this.aggregateType = aggregateType;
            return this;
        }

        public NewOutboxEvent aggregateId(long aggregateId) {
            this.aggregateId = aggregateId;
            return this;
        }

        public NewOutboxEvent payload(String payload) {
            this.payload = payload;
            return this;
        }

        public NewOutboxEvent status(String status) {
            this.status = status;
            return this;
        }

        public NewOutboxEvent attemptCount(int attemptCount) {
            this.attemptCount = attemptCount;
            return this;
        }

        public NewOutboxEvent publishedAt(Instant publishedAt) {
            this.publishedAt = publishedAt;
            return this;
        }

        public NewOutboxEvent lockedUntil(Instant lockedUntil) {
            this.lockedUntil = lockedUntil;
            return this;
        }

        public NewOutboxEvent createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        private Object[] args() {
            return new Object[] {
                eventType,
                subscriber,
                lane,
                aggregateType,
                aggregateId,
                payload,
                status,
                attemptCount,
                utc(publishedAt),
                utc(lockedUntil),
                utc(createdAt),
                utc(createdAt)
            };
        }
    }
}
