package com.moewadeul.spotdetail.page.application;

import static com.moewadeul.common.testsupport.BakjiDetailFixture.aBakjiDetail;
import static com.moewadeul.common.testsupport.SpotFixture.aSpot;
import static com.moewadeul.common.testsupport.SyncJobRunFixture.aSyncJobRun;
import static com.moewadeul.member.account.domain.MemberBuilder.aMember;
import static com.moewadeul.spotdetail.page.application.SpotDetailFixture.RIDGE_LAT;
import static com.moewadeul.spotdetail.page.application.SpotDetailFixture.RIDGE_LNG;
import static org.assertj.core.api.Assertions.assertThat;

import com.moewadeul.common.testsupport.BakjiDetailFixture;
import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MemberFixture;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.common.testsupport.SpotFixture;
import com.moewadeul.common.testsupport.SyncJobRunFixture;
import com.moewadeul.member.account.domain.MemberStatus;
import com.moewadeul.spot.publicspot.domain.PublicSpotOperatingStatus;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class SpotDetailClosureAndSyncIntegrationTest {

    @Autowired
    private BakjiDetailFixture bakjiDetailFixture;

    @Autowired
    private SyncJobRunFixture syncJobRunFixture;

    @Autowired
    private MemberFixture memberFixture;

    @Autowired
    private SpotFixture spotFixture;

    @Autowired
    private SpotDetailQueryService spotDetailQueryService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private MutableClock clock;

    private SpotDetailFixture fixture;

    @BeforeEach
    void setUp() {
        fixture = new SpotDetailFixture(jdbcTemplate, memberFixture);
    }

    @Test
    @DisplayName("[F-05] 휴장 기간이 한국 날짜로 시작되면 휴장으로, 시작 전날이면 휴장이 아닌 것으로 판정한다")
    void judgesClosedNowByKoreanDate() {
        // given
        long spotId = spotFixture.insert(aSpot().type("CAMPSITE").at(RIDGE_LAT, RIDGE_LNG));
        fixture.insertPublicDetail(
                spotId,
                "GOCAMPING",
                null,
                null,
                "OPERATING",
                LocalDate.parse("2026-11-01"),
                LocalDate.parse("2027-03-31"));

        // when
        clock.setInstant(Instant.parse("2026-10-31T14:30:00Z"));
        SpotDetailView beforeClosure = spotDetailQueryService.findDetail(spotId);
        // when
        clock.setInstant(Instant.parse("2026-10-31T15:30:00Z"));
        SpotDetailView duringClosure = spotDetailQueryService.findDetail(spotId);

        // then
        assertThat(beforeClosure.publicDetail().closedNow()).isFalse();
        assertThat(duringClosure.publicDetail().closedNow()).isTrue();
        assertThat(duringClosure.publicDetail().operatingStatus()).isEqualTo(PublicSpotOperatingStatus.OPERATING);
        assertThat(duringClosure.publicDetail().closedFrom()).isEqualTo(LocalDate.parse("2026-11-01"));
        assertThat(duringClosure.publicDetail().closedUntil()).isEqualTo(LocalDate.parse("2027-03-31"));
    }

    @Test
    @DisplayName("[F-05] 휴장 기간이 없고 운영 상태가 휴장이면 휴장으로 판정한다")
    void judgesClosedNowByOperatingStatusWithoutPeriod() {
        // given
        long spotId = spotFixture.insert(aSpot().type("CAMPSITE").at(RIDGE_LAT, RIDGE_LNG));
        fixture.insertPublicDetail(spotId, "GOCAMPING", null, null, "TEMPORARILY_CLOSED", null, null);

        // when
        SpotDetailView detail = spotDetailQueryService.findDetail(spotId);

        // then
        assertThat(detail.publicDetail().operatingStatus()).isEqualTo(PublicSpotOperatingStatus.TEMPORARILY_CLOSED);
        assertThat(detail.publicDetail().closedNow()).isTrue();
    }

    @Test
    @DisplayName("[F-05] 점검 시각은 장소 원천과 같은 종류에서 마지막으로 성공한 동기화의 종료 시각이고, 실패와 실행 중인 기록은 무시한다")
    void reportsLatestCompletedSyncFinishTimeOfSameSource() {
        // given
        long spotId = spotFixture.insert(aSpot().type("CAMPSITE").at(RIDGE_LAT, RIDGE_LNG));
        fixture.insertPublicDetail(spotId, "GOCAMPING", null, null, "OPERATING", null, null);
        insertSyncRun("GOCAMPING", "COMPLETED", "2026-10-01T03:00:00.000000Z", "2026-10-01T03:10:00.000000Z");
        insertSyncRun("GOCAMPING", "COMPLETED", "2026-10-02T03:00:00.000000Z", "2026-10-02T03:12:30.500000Z");
        insertSyncRun("GOCAMPING", "FAILED", "2026-10-03T03:00:00.000000Z", "2026-10-03T03:05:00.000000Z");
        insertSyncRun("GOCAMPING", "RUNNING", "2026-10-04T03:00:00.000000Z", null);
        insertSyncRun("FOREST", "COMPLETED", "2026-10-05T03:00:00.000000Z", "2026-10-05T03:01:00.000000Z");

        // when
        SpotDetailView detail = spotDetailQueryService.findDetail(spotId);

        // then
        assertThat(detail.publicDetail().checkedAt()).isEqualTo(Instant.parse("2026-10-02T03:12:30.500Z"));
    }

    @Test
    @DisplayName("[F-05] 성공한 동기화 기록이 없거나 다른 종류뿐이면 점검 시각은 null이다")
    void returnsNullCheckedAtWithoutCompletedRunOfSameSource() {
        // given
        long spotId = spotFixture.insert(aSpot().type("CAMPSITE").at(RIDGE_LAT, RIDGE_LNG));
        fixture.insertPublicDetail(spotId, "GOCAMPING", null, null, "OPERATING", null, null);

        // when, then
        assertThat(spotDetailQueryService.findDetail(spotId).publicDetail().checkedAt())
                .isNull();

        // when, then
        insertSyncRun("FOREST", "COMPLETED", "2026-10-05T03:00:00.000000Z", "2026-10-05T03:01:00.000000Z");
        insertSyncRun("GOCAMPING", "FAILED", "2026-10-06T03:00:00.000000Z", "2026-10-06T03:01:00.000000Z");
        assertThat(spotDetailQueryService.findDetail(spotId).publicDetail().checkedAt())
                .isNull();
    }

    @Test
    @DisplayName("[F-05] 자연휴양림 상세의 점검 시각은 자연휴양림 동기화 기록을 따른다")
    void forestDetailUsesForestSyncRuns() {
        // given
        long spotId = spotFixture.insert(aSpot().type("FOREST").at(RIDGE_LAT, RIDGE_LNG));
        fixture.insertPublicDetail(spotId, "FOREST", null, LocalDate.parse("2025-12-31"), null, null, null);
        insertSyncRun("GOCAMPING", "COMPLETED", "2026-10-07T03:00:00.000000Z", "2026-10-07T03:30:00.000000Z");
        insertSyncRun("FOREST", "COMPLETED", "2026-10-05T03:00:00.000000Z", "2026-10-05T03:01:00.000000Z");

        // when
        SpotDetailView detail = spotDetailQueryService.findDetail(spotId);

        // then
        assertThat(detail.publicDetail().checkedAt()).isEqualTo(Instant.parse("2026-10-05T03:01:00Z"));
    }

    @Test
    @DisplayName("[F-05] 박지 상세에는 공공데이터 상세가 없으므로 동기화 기록이 있어도 점검 시각을 주지 않는다")
    void bakjiHasNoCheckedAt() {
        // given
        long spotId = spotFixture.insert(aSpot().at(RIDGE_LAT, RIDGE_LNG));
        bakjiDetailFixture.insert(aBakjiDetail(
                spotId,
                memberFixture.save(aMember().status(MemberStatus.ACTIVE)).getId()));
        insertSyncRun("GOCAMPING", "COMPLETED", "2026-10-07T03:00:00.000000Z", "2026-10-07T03:30:00.000000Z");

        // when
        SpotDetailView detail = spotDetailQueryService.findDetail(spotId);

        // then
        assertThat(detail.publicDetail()).isNull();
    }

    private void insertSyncRun(String jobType, String status, String startedAt, String finishedAt) {
        syncJobRunFixture.insert(aSyncJobRun(jobType)
                .status(status)
                .startedAt(Instant.parse(startedAt))
                .finishedAt(finishedAt == null ? null : Instant.parse(finishedAt)));
    }
}
