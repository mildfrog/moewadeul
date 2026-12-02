package com.moewadeul.idempotency.cleanup.application;

import static com.moewadeul.common.testsupport.IdempotencyRecordRowFixture.anIdempotencyRecord;
import static org.assertj.core.api.Assertions.assertThat;

import com.moewadeul.common.testsupport.IdempotencyRecordRowFixture;
import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MemberFixture;
import com.moewadeul.common.testsupport.MutableClock;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class IdempotencyRecordCleanupIntegrationTest {

    private static final Duration ONE_SECOND = Duration.ofSeconds(1);

    @Autowired
    private MemberFixture memberFixture;

    @Autowired
    private IdempotencyRecordCleaner cleaner;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private IdempotencyRecordRowFixture recordFixture;

    @Autowired
    private MutableClock clock;

    @Test
    @DisplayName("[NFR-03] 만든 지 하루보다 1초 더 지난 기록은 지우고, 정확히 하루 된 기록과 그보다 새 기록은 남긴다")
    void deletesOnlyRecordsOlderThanRetention() {
        long memberId = memberFixture.save().getId();
        Instant cutoff = clock.instant().minus(IdempotencyRecordCleaner.RETENTION);
        insertRecord(memberId, "older", cutoff.minus(ONE_SECOND));
        insertRecord(memberId, "exact", cutoff);
        insertRecord(memberId, "newer", cutoff.plus(ONE_SECOND));

        int deleted = cleaner.deleteExpired();

        assertThat(deleted).isEqualTo(1);
        assertThat(exists(memberId, "older")).isFalse();
        assertThat(exists(memberId, "exact")).isTrue();
        assertThat(exists(memberId, "newer")).isTrue();
    }

    @Test
    @DisplayName("[NFR-03] 시계가 움직여 하루를 넘기면 그때부터 삭제 대상이 된다")
    void recordBecomesDeletableWhenClockPassesRetention() {
        long memberId = memberFixture.save().getId();
        insertRecord(memberId, "key-1", clock.instant());

        assertThat(cleaner.deleteExpired()).isZero();
        clock.advance(IdempotencyRecordCleaner.RETENTION);
        assertThat(cleaner.deleteExpired()).isZero();
        clock.advance(ONE_SECOND);

        assertThat(cleaner.deleteExpired()).isEqualTo(1);
        assertThat(exists(memberId, "key-1")).isFalse();
    }

    private void insertRecord(long memberId, String key, Instant createdAt) {
        recordFixture.insert(anIdempotencyRecord(memberId, key).createdAt(createdAt));
    }

    private boolean exists(long memberId, String key) {
        Integer found = jdbc.queryForObject(
                "SELECT COUNT(*) FROM idempotency_record WHERE member_id = ? AND idempotency_key = ?",
                Integer.class,
                memberId,
                key);
        return found != null && found == 1;
    }
}
