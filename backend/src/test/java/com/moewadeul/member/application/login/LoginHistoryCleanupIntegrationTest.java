package com.moewadeul.member.application.login;

import static com.moewadeul.common.testsupport.LoginHistoryRowFixture.aLoginHistory;
import static org.assertj.core.api.Assertions.assertThat;

import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.LoginHistoryRowFixture;
import com.moewadeul.common.testsupport.LoginHistoryRowFixture.NewLoginHistory;
import com.moewadeul.common.testsupport.MutableClock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class LoginHistoryCleanupIntegrationTest {

    private static final Duration ONE_SECOND = Duration.ofSeconds(1);

    @Autowired
    private LoginHistoryCleanupService cleanupService;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private LoginHistoryRowFixture loginHistoryFixture;

    @Autowired
    private MutableClock clock;

    @Test
    @DisplayName("[F-02][PV-06] 3개월보다 1초 더 오래된 로그인 기록은 지우고, 정확히 3개월 된 기록과 그보다 새 기록은 남긴다")
    void deletesOnlyRecordsOlderThanThreeMonths() {
        Instant cutoff = cutoff();
        long older = insertRecord(cutoff.minus(ONE_SECOND));
        long exact = insertRecord(cutoff);
        long newer = insertRecord(cutoff.plus(ONE_SECOND));

        int deleted = cleanupService.deleteExpired();

        assertThat(deleted).isEqualTo(1);
        assertThat(exists(older)).isFalse();
        assertThat(exists(exact)).isTrue();
        assertThat(exists(newer)).isTrue();
    }

    @Test
    @DisplayName("[F-02][PV-06] 3개월은 일수가 아니라 달력 기준이라, 5월 31일에는 2월 28일보다 오래된 기록만 지운다")
    void cutoffFollowsCalendarMonths() {
        clock.setInstant(Instant.parse("2026-05-31T03:00:00Z"));
        long older = insertRecord(Instant.parse("2026-02-28T02:59:59Z"));
        long exact = insertRecord(Instant.parse("2026-02-28T03:00:00Z"));

        int deleted = cleanupService.deleteExpired();

        assertThat(deleted).isEqualTo(1);
        assertThat(exists(older)).isFalse();
        assertThat(exists(exact)).isTrue();
    }

    @Test
    @DisplayName("[F-02][PV-06] 시계가 움직여 3개월을 넘기면 그때부터 삭제 대상이 된다")
    void recordBecomesDeletableWhenClockPassesRetention() {
        long id = insertRecord(clock.instant());

        assertThat(cleanupService.deleteExpired()).isZero();
        clock.setInstant(clock.instant().atZone(ZoneOffset.UTC).plusMonths(3).toInstant());
        assertThat(cleanupService.deleteExpired()).isZero();
        clock.advance(ONE_SECOND);

        assertThat(cleanupService.deleteExpired()).isEqualTo(1);
        assertThat(exists(id)).isFalse();
    }

    @Test
    @DisplayName("[F-02][PV-06] 한 번에 지우는 상한보다 대상이 많아도 모두 지우고, 새 기록은 남긴다")
    void deletesAllExpiredRowsBeyondBatchSize() {
        int total = LoginHistoryCleanupService.BATCH_SIZE + 1;
        insertExpiredRecords(total);
        long recent = insertRecord(clock.instant());

        int deleted = cleanupService.deleteExpired();

        assertThat(deleted).isEqualTo(total);
        assertThat(count()).isEqualTo(1);
        assertThat(exists(recent)).isTrue();
    }

    @Test
    @DisplayName("[F-02][PV-06] 지울 것이 없으면 0을 돌려준다")
    void returnsZeroWhenNothingToDelete() {
        insertRecord(clock.instant());

        assertThat(cleanupService.deleteExpired()).isZero();
        assertThat(count()).isEqualTo(1);
    }

    private Instant cutoff() {
        return clock.instant()
                .atZone(ZoneOffset.UTC)
                .minus(LoginHistoryCleanupService.RETENTION)
                .toInstant();
    }

    private long insertRecord(Instant createdAt) {
        return loginHistoryFixture.insert(aLoginHistory().createdAt(createdAt));
    }

    private void insertExpiredRecords(int count) {
        Instant expiredAt = cutoff().minus(ONE_SECOND);
        List<NewLoginHistory> rows = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            rows.add(aLoginHistory().createdAt(expiredAt));
        }
        loginHistoryFixture.insertAll(rows);
    }

    private boolean exists(long id) {
        Integer found = jdbc.queryForObject("SELECT COUNT(*) FROM login_history WHERE id = ?", Integer.class, id);
        return found != null && found == 1;
    }

    private int count() {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM login_history", Integer.class);
        return count == null ? 0 : count;
    }
}
