package com.moewadeul.spot.moderation.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MemberFixture;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.spot.bakji.application.BakjiFeedbackFixture;
import com.moewadeul.spot.place.domain.GeoPoint;
import com.moewadeul.spot.place.domain.ParkAreaJudgement;
import com.moewadeul.spot.place.domain.Spot;
import com.moewadeul.spot.place.domain.SpotErrorCode;
import com.moewadeul.spot.place.domain.SpotRepository;
import com.moewadeul.spot.publicspot.application.PublicSpotCommand;
import com.moewadeul.spot.publicspot.application.PublicSpotSyncService;
import com.moewadeul.spot.publicspot.domain.PublicSpotSource;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@Tag("concurrency")
@IntegrationTest
class SpotModerationConcurrencyIntegrationTest {

    private static final int PENDING_REVIEW_REPORTS = 5;
    private static final String EXTERNAL_ID = "100";
    private static final String REPORT_REASON = "CLOSED";
    private static final String REPORT_DETAIL = "길이 막혔다";

    @Autowired
    private MemberFixture memberFixture;

    @Autowired
    private SpotModerationService spotModerationService;

    @Autowired
    private BakjiFeedbackFixture bakjiFeedbackFixture;

    @Autowired
    private SpotRepository spotRepository;

    @Autowired
    private PublicSpotSyncService publicSpotSyncService;

    @Autowired
    private JdbcTemplate jdbc;

    @RepeatedTest(5)
    @DisplayName("[F-21] 같은 장소를 관리자 2명이 동시에 숨기면 1건만 성공하고 나머지는 SPOT_INVALID_STATE이며 감사 로그는 한 줄이다")
    void concurrentHidesSucceedOnce() throws Exception {
        // given
        long spotId = saveBakji();
        long firstAdmin = memberFixture.save().getId();
        long secondAdmin = memberFixture.save().getId();

        // when
        List<Throwable> failures = runConcurrently(List.of(
                () -> spotModerationService.hide(spotId, firstAdmin),
                () -> spotModerationService.hide(spotId, secondAdmin)));

        // then
        assertThat(failures).hasSize(1);
        assertThat(failures.get(0))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(SpotErrorCode.SPOT_INVALID_STATE));
        assertThat(statusOf(spotId)).isEqualTo("HIDDEN");
        assertThat(auditCount("SPOT_HIDE")).isEqualTo(1);
    }

    @RepeatedTest(5)
    @DisplayName("[F-21] 같은 장소를 동시에 복구하면 1건만 성공하고 나머지는 SPOT_INVALID_STATE이며 감사 로그는 한 줄이다")
    void concurrentRestoresSucceedOnce() throws Exception {
        // given
        long spotId = saveBakji();
        long admin = memberFixture.save().getId();
        spotModerationService.hide(spotId, admin);
        jdbc.update("DELETE FROM admin_audit_log");

        // when
        List<Throwable> failures = runConcurrently(List.of(
                () -> spotModerationService.restore(spotId, admin),
                () -> spotModerationService.restore(spotId, admin)));

        // then
        assertThat(failures).hasSize(1);
        assertThat(failures.get(0))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(SpotErrorCode.SPOT_INVALID_STATE));
        assertThat(statusOf(spotId)).isEqualTo("ACTIVE");
        assertThat(auditCount("SPOT_RESTORE")).isEqualTo(1);
    }

    @RepeatedTest(5)
    @DisplayName("[F-08][F-21] 복구와 신고가 동시에 오면 신고가 복구 전이든 뒤든 검토 전 신고 수와 박지 상태가 일관된다")
    void restoreRacingReportStaysConsistent() throws Exception {
        // given
        long spotId = saveBakji();
        for (int i = 0; i < PENDING_REVIEW_REPORTS - 1; i++) {
            bakjiFeedbackFixture.reportProblem(memberFixture.save().getId(), spotId, REPORT_REASON, REPORT_DETAIL);
        }
        long fifthReporter = memberFixture.save().getId();
        bakjiFeedbackFixture.reportProblem(fifthReporter, spotId, REPORT_REASON, REPORT_DETAIL);
        assertThat(statusOf(spotId)).isEqualTo("PENDING_REVIEW");
        long admin = memberFixture.save().getId();
        long lateReporter = memberFixture.save().getId();

        // when
        List<Throwable> failures = runConcurrently(List.of(() -> spotModerationService.restore(spotId, admin), () -> {
            bakjiFeedbackFixture.reportProblem(lateReporter, spotId, REPORT_REASON, REPORT_DETAIL);
            return null;
        }));

        // then
        long totalReports = count("SELECT COUNT(*) FROM bakji_report WHERE spot_id = ?", spotId);
        long unreviewed = count("SELECT COUNT(*) FROM bakji_report WHERE spot_id = ? AND reviewed_at IS NULL", spotId);
        assertThat(statusOf(spotId)).isEqualTo("ACTIVE");
        if (failures.isEmpty()) {
            assertThat(totalReports).isEqualTo(PENDING_REVIEW_REPORTS + 1);
            assertThat(unreviewed).isEqualTo(1);
        } else {
            assertThat(failures).hasSize(1);
            assertThat(failures.get(0))
                    .isInstanceOfSatisfying(
                            BusinessException.class,
                            e -> assertThat(e.getErrorCode().name()).isEqualTo("NOT_FOUND"));
            assertThat(totalReports).isEqualTo(PENDING_REVIEW_REPORTS);
            assertThat(unreviewed).isZero();
        }
        assertThat(auditCount("SPOT_RESTORE")).isEqualTo(1);
    }

    @RepeatedTest(20)
    @DisplayName("[F-06][F-21] 관리자 숨김과 동기화 원천 삭제가 같은 공공데이터 장소에 동시에 와도 데드락 없이 어느 한쪽이 숨기고, 원천 삭제 표시는 동기화가 숨긴 때만 남는다")
    void hideRacingSourceRemovalStaysConsistent() throws Exception {
        // given
        long spotId = savePublicSpot();
        long admin = memberFixture.save().getId();
        AtomicInteger hiddenBySync = new AtomicInteger();

        // when
        List<Throwable> failures = runConcurrently(List.of(() -> spotModerationService.hide(spotId, admin), () -> {
            hiddenBySync.set(publicSpotSyncService.markRemoved(PublicSpotSource.GOCAMPING, List.of(EXTERNAL_ID)));
            return null;
        }));

        // then
        assertThat(statusOf(spotId)).isEqualTo("HIDDEN");
        if (failures.isEmpty()) {
            assertThat(hiddenBySync.get()).isZero();
            assertThat(sourceRemovedAt(spotId)).isNull();
            assertThat(auditCount("SPOT_HIDE")).isEqualTo(1);
        } else {
            assertThat(failures).hasSize(1);
            assertThat(failures.get(0))
                    .isInstanceOfSatisfying(
                            BusinessException.class,
                            e -> assertThat(e.getErrorCode()).isEqualTo(SpotErrorCode.SPOT_INVALID_STATE));
            assertThat(hiddenBySync.get()).isEqualTo(1);
            assertThat(sourceRemovedAt(spotId)).isNotNull();
            assertThat(auditCount("SPOT_HIDE")).isZero();
        }
    }

    @RepeatedTest(20)
    @DisplayName("[F-06][F-21] 관리자가 숨긴 공공데이터 장소의 복구와 동기화 원천 삭제가 동시에 와도 데드락 없이 복구는 성공하고, 동기화는 그 장소를 숨기지 않는다")
    void restoreRacingSourceRemovalStaysConsistent() throws Exception {
        // given
        long spotId = savePublicSpot();
        long admin = memberFixture.save().getId();
        spotModerationService.hide(spotId, admin);
        AtomicInteger hiddenBySync = new AtomicInteger();

        // when
        List<Throwable> failures = runConcurrently(List.of(() -> spotModerationService.restore(spotId, admin), () -> {
            hiddenBySync.set(publicSpotSyncService.markRemoved(PublicSpotSource.GOCAMPING, List.of(EXTERNAL_ID)));
            return null;
        }));

        // then
        assertThat(failures).isEmpty();
        assertThat(hiddenBySync.get()).isZero();
        assertThat(statusOf(spotId)).isEqualTo("ACTIVE");
        assertThat(sourceRemovedAt(spotId)).isNotNull();
    }

    @Test
    @DisplayName("[F-06][F-21] 관리자 복구가 커밋된 뒤 동기화가 후보를 읽어도 복구한 장소를 다시 숨기지 않는다")
    void sourceRemovalAfterRestoreCommitKeepsRestoredSpot() {
        // given
        long spotId = savePublicSpot();
        long admin = memberFixture.save().getId();
        spotModerationService.hide(spotId, admin);
        spotModerationService.restore(spotId, admin);

        // when
        int hidden = publicSpotSyncService.markRemoved(PublicSpotSource.GOCAMPING, List.of(EXTERNAL_ID));

        // then
        assertThat(hidden).isZero();
        assertThat(statusOf(spotId)).isEqualTo("ACTIVE");
        assertThat(sourceRemovedAt(spotId)).isNotNull();
    }

    @RepeatedTest(20)
    @DisplayName("[F-06][F-21] 동기화가 여러 장소를 한 번에 숨기는 동안 관리자가 그 장소들을 반대 순서로 숨겨도 데드락 없이 각 장소가 한 번만 숨겨진다")
    void bulkSourceRemovalRacingHidesStaysConsistent() throws Exception {
        // given
        List<String> externalIds = List.of("b1", "b2", "b3", "b4", "b5");
        List<Long> spotIds = new ArrayList<>();
        for (String externalId : externalIds) {
            spotIds.add(savePublicSpot(externalId));
        }
        long admin = memberFixture.save().getId();
        // 표가 작고 통계가 최신이면 옵티마이저가 상태 인덱스를 골라 잠금 순서가 기본 키 순서가 아니게 된다.
        jdbc.execute("ANALYZE TABLE spot");
        List<Callable<Object>> tasks = new ArrayList<>();
        tasks.add(() -> publicSpotSyncService.markRemoved(PublicSpotSource.GOCAMPING, externalIds));
        for (int i = spotIds.size() - 1; i >= 0; i--) {
            long spotId = spotIds.get(i);
            tasks.add(() -> {
                spotModerationService.hide(spotId, admin);
                return null;
            });
        }

        // when
        List<Throwable> failures = runConcurrently(tasks);

        // then
        assertThat(failures)
                .allSatisfy(failure -> assertThat(failure)
                        .isInstanceOfSatisfying(
                                BusinessException.class,
                                e -> assertThat(e.getErrorCode()).isEqualTo(SpotErrorCode.SPOT_INVALID_STATE)));
        for (long spotId : spotIds) {
            assertThat(statusOf(spotId)).isEqualTo("HIDDEN");
        }
    }

    @RepeatedTest(50)
    @DisplayName("[F-06][F-21] 원천 삭제로 숨긴 공공데이터 장소의 관리자 복구와 재등장 적재가 동시에 와도 데드락 없이 장소는 ACTIVE이고 삭제 표시는 지워진다")
    void restoreRacingResurfacingUpsertStaysConsistent() throws Exception {
        // given
        long spotId = savePublicSpot();
        long admin = memberFixture.save().getId();
        publicSpotSyncService.markRemoved(PublicSpotSource.GOCAMPING, List.of(EXTERNAL_ID));

        // when
        List<Throwable> failures = runConcurrently(List.of(() -> spotModerationService.restore(spotId, admin), () -> {
            upsertPublicSpot();
            return null;
        }));

        // then
        if (!failures.isEmpty()) {
            assertThat(failures).hasSize(1);
            assertThat(failures.get(0))
                    .isInstanceOfSatisfying(
                            BusinessException.class,
                            e -> assertThat(e.getErrorCode()).isEqualTo(SpotErrorCode.SPOT_INVALID_STATE));
        }
        assertThat(statusOf(spotId)).isEqualTo("ACTIVE");
        assertThat(sourceRemovedAt(spotId)).isNull();
    }

    private long savePublicSpot() {
        return savePublicSpot(EXTERNAL_ID);
    }

    private long savePublicSpot(String externalId) {
        upsertPublicSpot(externalId);
        return jdbc.queryForObject(
                "SELECT spot_id FROM public_spot_detail WHERE source = 'GOCAMPING' AND external_id = ?",
                Long.class,
                externalId);
    }

    private void upsertPublicSpot() {
        upsertPublicSpot(EXTERNAL_ID);
    }

    private void upsertPublicSpot(String externalId) {
        publicSpotSyncService.upsert(
                PublicSpotSource.GOCAMPING,
                List.of(new PublicSpotCommand(
                        externalId,
                        "솔숲 야영장",
                        37.8813,
                        127.7298,
                        "강원 춘천시 남산면 1",
                        "일반야영장",
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        Set.of())));
    }

    private Timestamp sourceRemovedAt(long spotId) {
        return jdbc.queryForObject(
                "SELECT source_removed_at FROM public_spot_detail WHERE spot_id = ?", Timestamp.class, spotId);
    }

    private long saveBakji() {
        Spot spot = Spot.bakji(
                "능선 끝 평지",
                new GeoPoint(37.25, 127.25),
                ParkAreaJudgement.outside(MutableClock.DEFAULT_INSTANT),
                MutableClock.DEFAULT_INSTANT);
        return spotRepository.save(spot).getId();
    }

    private String statusOf(long spotId) {
        return jdbc.queryForObject("SELECT status FROM spot WHERE id = ?", String.class, spotId);
    }

    private int auditCount(String action) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM admin_audit_log WHERE action = ?", Integer.class, action);
    }

    private long count(String sql, Object... args) {
        return jdbc.queryForObject(sql, Long.class, args);
    }

    private List<Throwable> runConcurrently(List<Callable<Object>> tasks) throws Exception {
        int threads = tasks.size();
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<Object>> futures = new ArrayList<>();
            for (Callable<Object> task : tasks) {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    return task.call();
                }));
            }
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            return collectFailures(futures);
        } finally {
            executor.shutdown();
            assertThat(executor.awaitTermination(30, TimeUnit.SECONDS)).isTrue();
        }
    }

    private List<Throwable> collectFailures(List<Future<Object>> futures) throws InterruptedException {
        List<Throwable> failures = new ArrayList<>();
        for (Future<Object> future : futures) {
            try {
                future.get(30, TimeUnit.SECONDS);
            } catch (ExecutionException e) {
                failures.add(e.getCause());
            } catch (TimeoutException e) {
                failures.add(e);
            }
        }
        return failures;
    }
}
