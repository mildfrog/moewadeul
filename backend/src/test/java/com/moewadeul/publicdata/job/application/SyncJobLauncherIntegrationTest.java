package com.moewadeul.publicdata.job.application;

import static com.moewadeul.common.testsupport.ProtectedAreaFixture.aProtectedArea;
import static com.moewadeul.common.testsupport.SpotFixture.aSpot;
import static com.moewadeul.common.testsupport.SyncJobRunFixture.aSyncJobRun;
import static com.moewadeul.member.account.domain.MemberBuilder.aMember;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MemberRepositoryFixture;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.common.testsupport.ProtectedAreaFixture;
import com.moewadeul.common.testsupport.SpotFixture;
import com.moewadeul.common.testsupport.SyncJobRunFixture;
import com.moewadeul.publicdata.job.domain.PublicDataErrorCode;
import com.moewadeul.publicdata.job.domain.SyncJobType;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class SyncJobLauncherIntegrationTest {

    private static final Duration AWAIT_TIMEOUT = Duration.ofSeconds(30);
    private static final Duration POLL_INTERVAL = Duration.ofMillis(50);
    private static final int FIXTURE_FOREST_COUNT = 3;

    @Autowired
    private SyncJobRunFixture syncJobRunFixture;

    @Autowired
    private SpotFixture spotFixture;

    @Autowired
    private ProtectedAreaFixture protectedAreaFixture;

    @Autowired
    private SyncJobLauncher syncJobLauncher;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private MutableClock clock;

    @Autowired
    private MemberRepositoryFixture memberRepository;

    private long adminId;

    @BeforeEach
    void setUp() {
        adminId = memberRepository.saveAndFlush(aMember().build()).getId();
    }

    @Test
    @DisplayName("[F-06] 휴양림 적재를 시작하면 실행 기록 ID를 바로 돌려주고, 작업이 끝나면 그 기록이 COMPLETED가 된다")
    void launchedForestLoadCompletes() throws InterruptedException {
        // when
        long runId = syncJobLauncher.launch(SyncJobType.FOREST, adminId);

        // then
        assertThat(awaitFinished(runId)).isEqualTo("COMPLETED");
        assertThat(jdbcTemplate.queryForObject("SELECT job_type FROM sync_job_run WHERE id = ?", String.class, runId))
                .isEqualTo("FOREST");
        assertThat(jdbcTemplate.queryForObject(
                        "SELECT processed_count FROM sync_job_run WHERE id = ?", Integer.class, runId))
                .isEqualTo(FIXTURE_FOREST_COUNT);
        assertThat(countRows("public_spot_detail WHERE source = 'FOREST'")).isEqualTo(FIXTURE_FOREST_COUNT);
    }

    @Test
    @DisplayName("[F-06] 공원 경계 적재를 시작하면 실행 기록 ID를 바로 돌려주고, 작업이 끝나면 그 기록이 COMPLETED가 된다")
    void launchedParkBoundaryLoadCompletes() throws InterruptedException {
        // when
        long runId = syncJobLauncher.launch(SyncJobType.PARK_BOUNDARY, adminId);

        // then
        assertThat(awaitFinished(runId)).isEqualTo("COMPLETED");
        assertThat(jdbcTemplate.queryForObject("SELECT job_type FROM sync_job_run WHERE id = ?", String.class, runId))
                .isEqualTo("PARK_BOUNDARY");
        assertThat(countRows("protected_area")).isPositive();
    }

    @Test
    @DisplayName("[F-06] 시작한 작업이 실패하면 실행 기록이 FAILED가 되고 오류 메시지가 남는다")
    void launchedJobFailureIsRecorded() throws InterruptedException {
        // given

        // when
        long runId = syncJobLauncher.launch(SyncJobType.GOCAMPING, adminId);

        // then
        assertThat(awaitFinished(runId)).isEqualTo("FAILED");
        assertThat(jdbcTemplate.queryForObject(
                        "SELECT error_message FROM sync_job_run WHERE id = ?", String.class, runId))
                .isNotBlank();
    }

    @Test
    @DisplayName("[F-06] 같은 종류의 작업이 실행 중이면 SYNC_JOB_ALREADY_RUNNING을 던지고 실행 기록을 만들지 않는다")
    void launchWhileRunningIsRejected() {
        // given
        insertRunningRun(SyncJobType.FOREST, clock.instant());

        // when, then
        assertThatThrownBy(() -> syncJobLauncher.launch(SyncJobType.FOREST, adminId))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(PublicDataErrorCode.SYNC_JOB_ALREADY_RUNNING));
        assertThat(countRows("sync_job_run")).isEqualTo(1);
    }

    @Test
    @DisplayName("[F-21] 관리자가 작업을 시작하면 같은 요청의 감사 로그가 한 줄 남고, 실행 중이라 거부된 요청은 남기지 않는다")
    void adminLaunchIsAudited() throws InterruptedException {
        // when
        long runId = syncJobLauncher.launch(SyncJobType.FOREST, adminId);
        awaitFinished(runId);

        // then
        assertThat(countRows("admin_audit_log")).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                        "SELECT CONCAT(admin_id, ':', action, ':', target_type, ':', target_id,"
                                + " ':', JSON_UNQUOTE(JSON_EXTRACT(detail, '$.jobType'))) FROM admin_audit_log",
                        String.class))
                .isEqualTo(adminId + ":SYNC_JOB_RUN:SYNC_JOB_RUN:" + runId + ":FOREST");
    }

    @Test
    @DisplayName("[F-21] 이미 같은 종류가 실행 중이라 거부된 관리자 요청은 감사 로그를 남기지 않는다")
    void rejectedLaunchIsNotAudited() {
        // given
        insertRunningRun(SyncJobType.FOREST, clock.instant());

        // when
        assertThatThrownBy(() -> syncJobLauncher.launch(SyncJobType.FOREST, adminId))
                .isInstanceOf(BusinessException.class);

        // then
        assertThat(countRows("admin_audit_log")).isZero();
    }

    @Test
    @DisplayName("[F-06] 박지 재판정을 시작하면 작업이 끝난 뒤 실행 기록이 COMPLETED가 되고, 경계 안 박지에 공원 경고가 붙는다")
    void launchedBakjiRejudgeCompletes() throws InterruptedException {
        // given
        long areaId = protectedAreaFixture.insert(aProtectedArea()
                .name("북한산")
                .longLatBoundary("MULTIPOLYGON(((126.9 37.6, 127.0 37.6, 127.0 37.7, 126.9 37.7, 126.9 37.6)))"));
        long spotId = insertBakji("경계 안 박지", 37.65, 126.95);

        // when
        long runId = syncJobLauncher.launch(SyncJobType.BAKJI_REJUDGE, adminId);

        // then
        assertThat(awaitFinished(runId)).isEqualTo("COMPLETED");
        assertThat(jdbcTemplate.queryForObject("SELECT job_type FROM sync_job_run WHERE id = ?", String.class, runId))
                .isEqualTo("BAKJI_REJUDGE");
        assertParkWarning(spotId, areaId);
    }

    @Test
    @DisplayName("[F-06] 공원 경계 적재가 성공하면 이어서 박지 재판정 실행 기록이 생겨 COMPLETED가 되고, 새 경계 안 박지에 공원 경고가 붙는다")
    void parkBoundaryLoadChainsBakjiRejudge() throws InterruptedException {
        // given
        long spotId = insertBakji("북한산 안 박지", 37.65, 126.95);

        // when
        long runId = syncJobLauncher.launch(SyncJobType.PARK_BOUNDARY, adminId);

        // then
        assertThat(awaitFinished(runId)).isEqualTo("COMPLETED");
        long rejudgeRunId = awaitRunOf(SyncJobType.BAKJI_REJUDGE);
        assertThat(awaitFinished(rejudgeRunId)).isEqualTo("COMPLETED");
        assertParkWarning(spotId, protectedAreaIdOf("북한산"));
    }

    private long awaitRunOf(SyncJobType jobType) throws InterruptedException {
        long deadline = System.nanoTime() + AWAIT_TIMEOUT.toNanos();
        while (System.nanoTime() < deadline) {
            Long runId =
                    jdbcTemplate
                            .queryForList("SELECT id FROM sync_job_run WHERE job_type = ?", Long.class, jobType.name())
                            .stream()
                            .findFirst()
                            .orElse(null);
            if (runId != null) {
                return runId;
            }
            Thread.sleep(POLL_INTERVAL);
        }
        throw new AssertionError(jobType + " 실행 기록이 " + AWAIT_TIMEOUT + " 안에 생기지 않았다.");
    }

    private void assertParkWarning(long spotId, long protectedAreaId) {
        Map<String, Object> row =
                jdbcTemplate.queryForMap("SELECT park_warning, protected_area_id FROM spot WHERE id = ?", spotId);
        assertThat(row.get("park_warning")).isEqualTo(true);
        assertThat(((Number) row.get("protected_area_id")).longValue()).isEqualTo(protectedAreaId);
    }

    private long protectedAreaIdOf(String name) {
        return jdbcTemplate.queryForObject("SELECT id FROM protected_area WHERE name = ?", Long.class, name);
    }

    private long insertBakji(String name, double latitude, double longitude) {
        return spotFixture.insert(aSpot().type("BAKJI").name(name).at(latitude, longitude));
    }

    private String awaitFinished(long runId) throws InterruptedException {
        long deadline = System.nanoTime() + AWAIT_TIMEOUT.toNanos();
        while (System.nanoTime() < deadline) {
            String status =
                    jdbcTemplate.queryForObject("SELECT status FROM sync_job_run WHERE id = ?", String.class, runId);
            if (!"RUNNING".equals(status)) {
                return status;
            }
            Thread.sleep(POLL_INTERVAL);
        }
        throw new AssertionError("실행 기록이 " + AWAIT_TIMEOUT + " 안에 끝나지 않았다. runId=" + runId);
    }

    private void insertRunningRun(SyncJobType jobType, Instant updatedAt) {
        syncJobRunFixture.insert(aSyncJobRun(jobType.name()).allTimestamps(updatedAt));
    }

    private int countRows(String tableAndCondition) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + tableAndCondition, Integer.class);
    }
}
