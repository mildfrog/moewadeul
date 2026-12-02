package com.moewadeul.outbox.cleanup.application;

import static com.moewadeul.common.testsupport.OutboxEventRowFixture.anOutboxEvent;
import static org.assertj.core.api.Assertions.assertThat;

import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.common.testsupport.OutboxEventRowFixture;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class OutboxEventCleanupIntegrationTest {

    private static final Duration ONE_SECOND = Duration.ofSeconds(1);

    @Autowired
    private OutboxEventCleaner cleaner;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private OutboxEventRowFixture outboxFixture;

    @Autowired
    private MutableClock clock;

    @Test
    @DisplayName("[NFR-04][PV-06] 발행한 지 7일보다 1초 더 지난 이벤트는 지우고, 정확히 7일 된 이벤트와 그보다 새 이벤트는 남긴다")
    void deletesOnlyPublishedEventsOlderThanRetention() {
        Instant cutoff = clock.instant().minus(OutboxEventCleaner.RETENTION);
        long older = insertEvent("PUBLISHED", cutoff.minus(ONE_SECOND));
        long exact = insertEvent("PUBLISHED", cutoff);
        long newer = insertEvent("PUBLISHED", cutoff.plus(ONE_SECOND));

        int deleted = cleaner.deleteExpired();

        assertThat(deleted).isEqualTo(1);
        assertThat(exists(older)).isFalse();
        assertThat(exists(exact)).isTrue();
        assertThat(exists(newer)).isTrue();
    }

    @Test
    @DisplayName("[NFR-04] 오래된 PENDING 이벤트와 보관 기간 안의 FAILED 이벤트는 지우지 않는다")
    void keepsOldPendingAndRecentFailedEvents() {
        Instant old = clock.instant().minus(Duration.ofDays(60));
        long pending = insertEvent("PENDING", null, old);
        long failed = insertEvent("FAILED", null, clock.instant().minus(Duration.ofDays(29)));
        long published = insertEvent("PUBLISHED", old);

        int deleted = cleaner.deleteExpired();

        assertThat(deleted).isEqualTo(1);
        assertThat(exists(pending)).isTrue();
        assertThat(exists(failed)).isTrue();
        assertThat(exists(published)).isFalse();
    }

    @Test
    @DisplayName("[NFR-04] 실패로 굳은 지 30일보다 1초 더 지난 FAILED 이벤트는 지우고, 정확히 30일 된 이벤트와 그보다 새 이벤트는 남긴다")
    void deletesOnlyFailedEventsOlderThanFailedRetention() {
        Instant cutoff = clock.instant().minus(OutboxEventCleaner.FAILED_RETENTION);
        long older = insertEvent("FAILED", null, cutoff.minus(ONE_SECOND));
        long exact = insertEvent("FAILED", null, cutoff);
        long newer = insertEvent("FAILED", null, cutoff.plus(ONE_SECOND));

        int deleted = cleaner.deleteExpired();

        assertThat(deleted).isEqualTo(1);
        assertThat(exists(older)).isFalse();
        assertThat(exists(exact)).isTrue();
        assertThat(exists(newer)).isTrue();
    }

    @Test
    @DisplayName("[NFR-04] 발행 보관 기간(7일)이 지난 PUBLISHED 이벤트와 실패 보관 기간(30일)이 지난 FAILED 이벤트를 함께 지우고 합계를 돌려준다")
    void deletesExpiredPublishedAndFailedTogether() {
        long published = insertEvent("PUBLISHED", clock.instant().minus(Duration.ofDays(8)));
        long failed = insertEvent("FAILED", null, clock.instant().minus(Duration.ofDays(31)));
        long recentFailed = insertEvent("FAILED", null, clock.instant().minus(Duration.ofDays(8)));

        int deleted = cleaner.deleteExpired();

        assertThat(deleted).isEqualTo(2);
        assertThat(exists(published)).isFalse();
        assertThat(exists(failed)).isFalse();
        assertThat(exists(recentFailed)).isTrue();
    }

    @Test
    @DisplayName("[NFR-04] 한 번에 지우는 상한보다 대상이 많아도 모두 지운다")
    void deletesAllExpiredEventsBeyondBatchSize() {
        int total = OutboxEventCleaner.BATCH_SIZE + 1;
        Instant old = clock.instant().minus(Duration.ofDays(30));
        for (int i = 0; i < total; i++) {
            insertEvent("PUBLISHED", old);
        }
        long recent = insertEvent("PUBLISHED", clock.instant());

        int deleted = cleaner.deleteExpired();

        assertThat(deleted).isEqualTo(total);
        assertThat(exists(recent)).isTrue();
    }

    private long insertEvent(String status, Instant publishedAt) {
        return insertEvent(status, publishedAt, publishedAt);
    }

    private long insertEvent(String status, Instant publishedAt, Instant createdAt) {
        return outboxFixture.insert(
                anOutboxEvent().status(status).publishedAt(publishedAt).createdAt(createdAt));
    }

    private boolean exists(long id) {
        Integer found = jdbc.queryForObject("SELECT COUNT(*) FROM outbox_event WHERE id = ?", Integer.class, id);
        return found != null && found == 1;
    }
}
