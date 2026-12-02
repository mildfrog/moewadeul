package com.moewadeul.spot.bakji.application;

import static com.moewadeul.common.testsupport.ProtectedAreaFixture.aProtectedArea;
import static com.moewadeul.common.testsupport.SpotFixture.aSpot;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.CommonErrorCode;
import com.moewadeul.common.error.ErrorCode;
import com.moewadeul.common.patch.PatchField;
import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MemberFixture;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.common.testsupport.ProtectedAreaFixture;
import com.moewadeul.common.testsupport.SpotFixture;
import com.moewadeul.common.testsupport.TestSequence;
import com.moewadeul.spot.bakji.domain.BakjiDuplicateCandidate;
import com.moewadeul.spot.bakji.domain.BakjiSubmission;
import com.moewadeul.spot.park.domain.ParkWarningTexts;
import com.moewadeul.spot.park.domain.ProtectedAreaSource;
import com.moewadeul.spot.park.domain.SpotParkWarning;
import com.moewadeul.spotdetail.page.application.SpotDetailQueryFixture;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class BakjiCommandServiceIntegrationTest {

    private static final String PARK_SQUARE = "MULTIPOLYGON(((127 37, 127.5 37, 127.5 37.5, 127 37.5, 127 37)))";
    private static final double INSIDE_PARK_LAT = 37.25;
    private static final double INSIDE_PARK_LNG = 127.25;
    private static final double OUTSIDE_LAT = 37.25;
    private static final double OUTSIDE_LNG = 127.75;

    private static final double DEGREES_PER_METER = Math.toDegrees(1.0 / 6_370_986.0);

    private static final String WARNED_GUIDE =
            "자연공원 내 지정 야영장 외 구역에서는 야영과 취사가 금지되며 과태료가 부과될 수 있어요. 가까운 지정 야영장을 이용해 주세요.";
    private static final ProtectedAreaSource AREA_SOURCE = ProtectedAreaSource.KDPA;
    private static final LocalDate AREA_SOURCE_DATE = LocalDate.of(2026, 1, 1);
    private static final String NORMAL_GUIDE = "머문 자리는 흔적 없이 정리해 주세요. 쓰레기는 모두 가져가 주세요.";
    private static final String CHECK_NOTICE =
            "뫼와들은 이곳에서 야영해도 되는지 확인하지 않았어요. 가기 전에 관할 시군청 산림과나 국유림관리소, 공원 사무소에 야영할 수 있는지 문의해 주세요."
                    + " 뫼와들은 제보된 정보를 보여 줄 뿐이며, 야영 중 발생하는 사고에 대해서는 책임지지 않아요.";

    @Autowired
    private ProtectedAreaFixture protectedAreaFixture;

    @Autowired
    private SpotFixture spotFixture;

    @Autowired
    private MemberFixture memberFixture;

    @Autowired
    private BakjiCommandService bakjiCommandService;

    @Autowired
    private SpotDetailQueryFixture spotDetailQueryFixture;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MutableClock clock;

    @Test
    @DisplayName("[F-07][SF-06] 박지를 제보하면 ACTIVE 박지와 제보자, 입력한 내용이 저장되고 경고 없는 안내 문구와 관할 기관 확인 안내를 돌려준다")
    void reportSavesBakjiWithReporter() {
        // given
        long reporterId = memberFixture.save().getId();

        // when
        BakjiSubmission submission = bakjiCommandService.report(
                reporterId, new BakjiReportCommand("능선 끝 평지", 37.6, 128.7, "바람이 약하다", true, false, "WEAK", "GRASS"));

        // then
        SpotRow spot = spotRow(submission.spotId());
        assertThat(spot.type()).isEqualTo("BAKJI");
        assertThat(spot.status()).isEqualTo("ACTIVE");
        assertThat(spot.name()).isEqualTo("능선 끝 평지");
        assertThat(spot.lat()).isCloseTo(37.6, within(1e-7));
        assertThat(spot.lng()).isCloseTo(128.7, within(1e-7));
        DetailRow detail = detailRow(submission.spotId());
        assertThat(detail.reporterId()).isEqualTo(reporterId);
        assertThat(detail.description()).isEqualTo("바람이 약하다");
        assertThat(detail.hasWater()).isTrue();
        assertThat(detail.hasToilet()).isFalse();
        assertThat(detail.signalLevel()).isEqualTo("WEAK");
        assertThat(detail.groundType()).isEqualTo("GRASS");
        assertThat(submission.parkWarning()).isEqualTo(SpotParkWarning.notWarned());
        assertThat(submission.guide()).isEqualTo(NORMAL_GUIDE);
        assertThat(submission.notice()).isEqualTo(CHECK_NOTICE);
        assertThat(submission.duplicateCandidates()).isEmpty();
    }

    @Test
    @DisplayName(
            "[F-07][SF-06] 공원 경계 안 좌표로 제보하면 경고, 공원 이름, 경계 데이터 출처·기준일, 참고용 고지, 야영 금지 안내를 돌려주고 확인 안내는 빼며 판정 결과를 저장한다")
    void reportInsideBoundaryWarnsWithAreaName() {
        // given
        String areaName = TestSequence.unique("설악산");
        long areaId = protectedAreaFixture.insert(aProtectedArea()
                .name(areaName)
                .source(AREA_SOURCE.name())
                .sourceDate(AREA_SOURCE_DATE)
                .longLatBoundary(PARK_SQUARE));
        long reporterId = memberFixture.save().getId();

        // when
        BakjiSubmission submission =
                bakjiCommandService.report(reporterId, minimalReport(INSIDE_PARK_LAT, INSIDE_PARK_LNG));

        // then
        assertThat(submission.parkWarning())
                .isEqualTo(new SpotParkWarning(
                        true, areaName, AREA_SOURCE, AREA_SOURCE_DATE, ParkWarningTexts.NOTICE, WARNED_GUIDE));
        assertThat(submission.guide()).isEqualTo(WARNED_GUIDE);
        assertThat(submission.notice()).isNull();
        SpotRow spot = spotRow(submission.spotId());
        assertThat(spot.parkWarning()).isTrue();
        assertThat(spot.protectedAreaId()).isEqualTo(areaId);
        assertThat(spot.areaCheckedAt()).isNotNull();
    }

    @Test
    @DisplayName("[F-07] 제보하면 50m 안의 ACTIVE 박지만 가까운 순서로 중복 후보에 담고, 51m 박지와 숨긴 박지, 야영장, 자기 자신은 뺀다")
    void reportListsDuplicateCandidatesWithinFiftyMeters() {
        // given
        double baseLat = 37.6;
        double baseLng = 128.7;
        long reporterId = memberFixture.save().getId();
        long at49 = bakjiCommandService
                .report(reporterId, namedReport("49m 박지", baseLat + 49 * DEGREES_PER_METER, baseLng))
                .spotId();
        long at20 = bakjiCommandService
                .report(reporterId, namedReport("20m 박지", baseLat + 20 * DEGREES_PER_METER, baseLng))
                .spotId();
        bakjiCommandService.report(reporterId, namedReport("51m 박지", baseLat + 51 * DEGREES_PER_METER, baseLng));
        spotFixture.insert(aSpot().status("PENDING_REVIEW")
                .at(baseLat + 10 * DEGREES_PER_METER, baseLng)
                .createdAt(MutableClock.DEFAULT_INSTANT));
        spotFixture.insert(aSpot().type("CAMPSITE")
                .at(baseLat + 5 * DEGREES_PER_METER, baseLng)
                .createdAt(MutableClock.DEFAULT_INSTANT));

        // when
        BakjiSubmission submission = bakjiCommandService.report(reporterId, namedReport("새 박지", baseLat, baseLng));

        // then
        assertThat(submission.duplicateCandidates())
                .containsExactly(
                        new BakjiDuplicateCandidate(at20, "20m 박지", 20),
                        new BakjiDuplicateCandidate(at49, "49m 박지", 49));
    }

    @Test
    @DisplayName("[F-07] 중복 후보는 최대 10개이고, 같은 거리의 박지는 장소 ID 순서로 준다")
    void reportLimitsDuplicateCandidatesToTen() {
        // given
        double baseLat = 37.6;
        double baseLng = 128.7;
        long reporterId = memberFixture.save().getId();
        List<Long> ids = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            ids.add(bakjiCommandService
                    .report(reporterId, namedReport("근처 " + i, baseLat + 10 * DEGREES_PER_METER, baseLng))
                    .spotId());
        }

        // when
        BakjiSubmission submission = bakjiCommandService.report(reporterId, namedReport("새 박지", baseLat, baseLng));

        // then
        assertThat(submission.duplicateCandidates())
                .extracting(BakjiDuplicateCandidate::spotId)
                .containsExactlyElementsOf(ids.subList(0, 10));
    }

    @Test
    @DisplayName("[F-07] 기상청 격자 밖 좌표나 허용하지 않는 값으로 제보하면 INVALID_INPUT으로 거부하고 아무것도 저장하지 않는다")
    void reportRejectsInvalidInput() {
        // given
        long reporterId = memberFixture.save().getId();
        BakjiReportCommand outsideGrid = minimalReport(35.6762, 139.6503);
        BakjiReportCommand badGroundType = new BakjiReportCommand("이름", 37.6, 128.7, null, true, true, null, "MUD");
        BakjiReportCommand badSignalLevel = new BakjiReportCommand("이름", 37.6, 128.7, null, true, true, "STRONG", null);
        BakjiReportCommand longDescription =
                new BakjiReportCommand("이름", 37.6, 128.7, "가".repeat(2001), true, true, null, null);

        // when & then
        for (BakjiReportCommand command : List.of(outsideGrid, badGroundType, badSignalLevel, longDescription)) {
            assertThatThrownBy(() -> bakjiCommandService.report(reporterId, command))
                    .isInstanceOfSatisfying(
                            BusinessException.class,
                            e -> assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.INVALID_INPUT));
        }
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM spot", Integer.class))
                .isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM bakji_detail", Integer.class))
                .isZero();
    }

    @Test
    @DisplayName("[F-07] 허용하지 않는 바닥 유형과 통신 상태의 오류 메시지는 올바른 조사로 허용 값을 알려 준다")
    void invalidEnumMessagesUseCorrectParticles() {
        // given
        long reporterId = memberFixture.save().getId();

        // when & then
        assertThatThrownBy(() -> bakjiCommandService.report(
                        reporterId, new BakjiReportCommand("이름", 37.6, 128.7, null, true, true, null, "MUD")))
                .hasMessage("바닥 유형은 SOIL, GRASS, GRAVEL, SAND, ROCK, DECK 중 하나여야 해요.");
        assertThatThrownBy(() -> bakjiCommandService.report(
                        reporterId, new BakjiReportCommand("이름", 37.6, 128.7, null, true, true, "STRONG", null)))
                .hasMessage("통신 상태는 NONE, WEAK, GOOD 중 하나여야 해요.");
    }

    @Test
    @DisplayName("[F-07] 제보자가 수정하면 보낸 필드만 바뀌고, null로 보낸 설명·통신 상태·바닥 유형은 지워지며, 안 보낸 필드는 그대로다")
    void reporterUpdatesOnlySentFields() {
        // given
        long reporterId = memberFixture.save().getId();
        long spotId = bakjiCommandService
                .report(
                        reporterId,
                        new BakjiReportCommand("능선 끝 평지", 37.6, 128.7, "바람이 약하다", true, false, "WEAK", "GRASS"))
                .spotId();
        clock.setInstant(MutableClock.DEFAULT_INSTANT.plusSeconds(3600));
        BakjiUpdateCommand command = updateCommand()
                .name(PatchField.of("계곡 옆 평지"))
                .hasToilet(PatchField.of(true))
                .description(PatchField.of(null))
                .signalLevel(PatchField.of(null))
                .build();

        // when
        BakjiSubmission submission = bakjiCommandService.update(reporterId, spotId, command);

        // then
        assertThat(submission.spotId()).isEqualTo(spotId);
        SpotRow spot = spotRow(spotId);
        assertThat(spot.name()).isEqualTo("계곡 옆 평지");
        assertThat(spot.lat()).isCloseTo(37.6, within(1e-7));
        DetailRow detail = detailRow(spotId);
        assertThat(detail.description()).isNull();
        assertThat(detail.hasWater()).isTrue();
        assertThat(detail.hasToilet()).isTrue();
        assertThat(detail.signalLevel()).isNull();
        assertThat(detail.groundType()).isEqualTo("GRASS");
        assertThat(detail.reporterId()).isEqualTo(reporterId);
    }

    @Test
    @DisplayName("[F-07] 다른 회원이 수정하거나 삭제하면 ACCESS_DENIED로 거부하고 박지는 그대로다")
    void otherMemberCannotUpdateOrDelete() {
        // given
        long reporterId = memberFixture.save().getId();
        long strangerId = memberFixture.save().getId();
        long spotId = bakjiCommandService
                .report(reporterId, minimalReport(37.6, 128.7))
                .spotId();

        // when & then
        BakjiUpdateCommand rename = updateCommand().name(PatchField.of("바꾼 이름")).build();
        assertThatThrownBy(() -> bakjiCommandService.update(strangerId, spotId, rename))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.ACCESS_DENIED));
        assertThatThrownBy(() -> bakjiCommandService.delete(strangerId, spotId))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.ACCESS_DENIED));
        SpotRow spot = spotRow(spotId);
        assertThat(spot.name()).isEqualTo("기본 박지");
        assertThat(spot.status()).isEqualTo("ACTIVE");
    }

    @Test
    @DisplayName("[F-07] 좌표를 경계 안에서 밖으로 옮기면 경고가 꺼지고 경계 ID가 비며, 같은 좌표를 다시 보내면 판정 시각이 그대로다")
    void movingCoordinateRejudgesBoundaryOnlyWhenChanged() {
        // given
        protectedAreaFixture.insert(aProtectedArea().longLatBoundary(PARK_SQUARE));
        long reporterId = memberFixture.save().getId();
        BakjiSubmission created =
                bakjiCommandService.report(reporterId, minimalReport(INSIDE_PARK_LAT, INSIDE_PARK_LNG));
        long spotId = created.spotId();
        assertThat(created.parkWarning().warned()).isTrue();
        Instant judgedAt = spotRow(spotId).areaCheckedAt();
        clock.setInstant(judgedAt.plusSeconds(3600));

        // when
        BakjiSubmission same = bakjiCommandService.update(
                reporterId,
                spotId,
                updateCommand()
                        .lat(PatchField.of(INSIDE_PARK_LAT))
                        .lng(PatchField.of(INSIDE_PARK_LNG))
                        .build());

        // then
        assertThat(same.parkWarning().warned()).isTrue();
        assertThat(spotRow(spotId).areaCheckedAt()).isEqualTo(judgedAt);

        // when
        BakjiSubmission moved = bakjiCommandService.update(
                reporterId,
                spotId,
                updateCommand()
                        .lat(PatchField.of(OUTSIDE_LAT))
                        .lng(PatchField.of(OUTSIDE_LNG))
                        .build());

        // then
        assertThat(moved.parkWarning()).isEqualTo(SpotParkWarning.notWarned());
        assertThat(moved.guide()).isEqualTo(NORMAL_GUIDE);
        assertThat(moved.notice()).isEqualTo(CHECK_NOTICE);
        SpotRow spot = spotRow(spotId);
        assertThat(spot.parkWarning()).isFalse();
        assertThat(spot.protectedAreaId()).isNull();
        assertThat(spot.areaCheckedAt()).isEqualTo(judgedAt.plusSeconds(3600));
        assertThat(spot.lat()).isCloseTo(OUTSIDE_LAT, within(1e-7));
        assertThat(spot.lng()).isCloseTo(OUTSIDE_LNG, within(1e-7));
    }

    @Test
    @DisplayName("[F-07] 수정하면 중복 후보를 수정한 뒤의 좌표로 계산한다")
    void updateComputesDuplicatesAtNewLocation() {
        // given
        long reporterId = memberFixture.save().getId();
        long neighbor = bakjiCommandService
                .report(reporterId, namedReport("이웃", 36.5, 128.0))
                .spotId();
        long spotId = bakjiCommandService
                .report(reporterId, minimalReport(37.6, 128.7))
                .spotId();

        // when
        BakjiSubmission submission = bakjiCommandService.update(
                reporterId,
                spotId,
                updateCommand()
                        .lat(PatchField.of(36.5 + 30 * DEGREES_PER_METER))
                        .lng(PatchField.of(128.0))
                        .build());

        // then
        assertThat(submission.duplicateCandidates()).containsExactly(new BakjiDuplicateCandidate(neighbor, "이웃", 30));
    }

    @Test
    @DisplayName("[F-07] 값이 규칙을 어기는 수정 요청은 INVALID_INPUT으로 거부하고 박지는 그대로다")
    void updateRejectsInvalidInput() {
        // given
        long reporterId = memberFixture.save().getId();
        long spotId = bakjiCommandService
                .report(reporterId, minimalReport(37.6, 128.7))
                .spotId();
        List<BakjiUpdateCommand> invalidCommands = List.of(
                updateCommand().lat(PatchField.of(37.7)).build(),
                updateCommand().lng(PatchField.of(128.8)).build(),
                updateCommand()
                        .lat(PatchField.of(null))
                        .lng(PatchField.of(null))
                        .build(),
                updateCommand()
                        .lat(PatchField.of(35.6762))
                        .lng(PatchField.of(139.6503))
                        .build(),
                updateCommand()
                        .lat(PatchField.of(91.0))
                        .lng(PatchField.of(128.8))
                        .build(),
                updateCommand().name(PatchField.of(null)).build(),
                updateCommand().name(PatchField.of(" ")).build(),
                updateCommand().name(PatchField.of("가".repeat(101))).build(),
                updateCommand().hasWater(PatchField.of(null)).build(),
                updateCommand().hasToilet(PatchField.of(null)).build(),
                updateCommand().description(PatchField.of("가".repeat(2001))).build(),
                updateCommand().groundType(PatchField.of("MUD")).build());

        // when & then
        for (BakjiUpdateCommand command : invalidCommands) {
            assertThatThrownBy(() -> bakjiCommandService.update(reporterId, spotId, command))
                    .isInstanceOfSatisfying(
                            BusinessException.class,
                            e -> assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.INVALID_INPUT));
        }
        SpotRow spot = spotRow(spotId);
        assertThat(spot.name()).isEqualTo("기본 박지");
        assertThat(spot.lat()).isCloseTo(37.6, within(1e-7));
    }

    @Test
    @DisplayName("[F-07] 제보자가 삭제하면 상태가 DELETED가 되어 장소 상세가 404가 되고, 다시 수정하거나 삭제해도 NOT_FOUND다")
    void deleteHidesBakji() {
        // given
        long reporterId = memberFixture.save().getId();
        long spotId = bakjiCommandService
                .report(reporterId, minimalReport(37.6, 128.7))
                .spotId();
        assertThat(spotDetailQueryFixture.find(spotId).spotId()).isEqualTo(spotId);

        // when
        bakjiCommandService.delete(reporterId, spotId);

        // then
        assertThat(spotRow(spotId).status()).isEqualTo("DELETED");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM bakji_detail WHERE spot_id = ?", Integer.class, spotId))
                .isEqualTo(1);
        assertNotFound(() -> spotDetailQueryFixture.find(spotId));
        assertNotFound(() -> bakjiCommandService.delete(reporterId, spotId));
        assertNotFound(() -> bakjiCommandService.update(
                reporterId, spotId, updateCommand().name(PatchField.of("x")).build()));
    }

    @Test
    @DisplayName("[F-07] 없는 장소, 공공데이터 장소, ACTIVE가 아닌 박지는 NOT_FOUND이고, 다른 회원의 비ACTIVE 박지도 403이 아니라 404다")
    void updateAndDeleteOfNonActiveBakjiAreNotFound() {
        // given
        long reporterId = memberFixture.save().getId();
        long strangerId = memberFixture.save().getId();
        long campsiteId =
                spotFixture.insert(aSpot().type("CAMPSITE").at(37.6, 128.7).createdAt(MutableClock.DEFAULT_INSTANT));
        long hiddenId = bakjiCommandService
                .report(reporterId, minimalReport(37.5, 128.6))
                .spotId();
        jdbc.update("UPDATE spot SET status = 'HIDDEN' WHERE id = ?", hiddenId);
        long pendingId = bakjiCommandService
                .report(reporterId, minimalReport(37.4, 128.5))
                .spotId();
        jdbc.update("UPDATE spot SET status = 'PENDING_REVIEW' WHERE id = ?", pendingId);
        BakjiUpdateCommand rename = updateCommand().name(PatchField.of("x")).build();

        // when & then
        for (long id : List.of(campsiteId, hiddenId, pendingId, 999_999L)) {
            assertNotFound(() -> bakjiCommandService.update(reporterId, id, rename));
            assertNotFound(() -> bakjiCommandService.delete(reporterId, id));
        }
        assertNotFound(() -> bakjiCommandService.update(strangerId, hiddenId, rename));
        assertNotFound(() -> bakjiCommandService.delete(strangerId, hiddenId));
    }

    private void assertNotFound(org.assertj.core.api.ThrowableAssert.ThrowingCallable callable) {
        assertThatThrownBy(callable).isInstanceOfSatisfying(BusinessException.class, e -> {
            ErrorCode code = e.getErrorCode();
            assertThat(code).isEqualTo(CommonErrorCode.NOT_FOUND);
        });
    }

    private static BakjiReportCommand minimalReport(double lat, double lng) {
        return namedReport("기본 박지", lat, lng);
    }

    private static BakjiReportCommand namedReport(String name, double lat, double lng) {
        return new BakjiReportCommand(name, lat, lng, null, false, false, null, null);
    }

    private static UpdateCommandBuilder updateCommand() {
        return new UpdateCommandBuilder();
    }

    private static final class UpdateCommandBuilder {
        private PatchField<String> name = PatchField.absent();
        private PatchField<Double> lat = PatchField.absent();
        private PatchField<Double> lng = PatchField.absent();
        private PatchField<String> description = PatchField.absent();
        private PatchField<Boolean> hasWater = PatchField.absent();
        private PatchField<Boolean> hasToilet = PatchField.absent();
        private PatchField<String> signalLevel = PatchField.absent();
        private PatchField<String> groundType = PatchField.absent();

        UpdateCommandBuilder name(PatchField<String> name) {
            this.name = name;
            return this;
        }

        UpdateCommandBuilder lat(PatchField<Double> lat) {
            this.lat = lat;
            return this;
        }

        UpdateCommandBuilder lng(PatchField<Double> lng) {
            this.lng = lng;
            return this;
        }

        UpdateCommandBuilder description(PatchField<String> description) {
            this.description = description;
            return this;
        }

        UpdateCommandBuilder hasWater(PatchField<Boolean> hasWater) {
            this.hasWater = hasWater;
            return this;
        }

        UpdateCommandBuilder hasToilet(PatchField<Boolean> hasToilet) {
            this.hasToilet = hasToilet;
            return this;
        }

        UpdateCommandBuilder signalLevel(PatchField<String> signalLevel) {
            this.signalLevel = signalLevel;
            return this;
        }

        UpdateCommandBuilder groundType(PatchField<String> groundType) {
            this.groundType = groundType;
            return this;
        }

        BakjiUpdateCommand build() {
            return new BakjiUpdateCommand(name, lat, lng, description, hasWater, hasToilet, signalLevel, groundType);
        }
    }

    private SpotRow spotRow(long spotId) {
        return jdbc.queryForObject(
                "SELECT type, status, name, ST_Latitude(location) AS lat, ST_Longitude(location) AS lng,"
                        + " park_warning, protected_area_id, area_checked_at FROM spot WHERE id = ?",
                (rs, rowNum) -> {
                    Timestamp checkedAt = rs.getTimestamp("area_checked_at");
                    return new SpotRow(
                            rs.getString("type"),
                            rs.getString("status"),
                            rs.getString("name"),
                            rs.getDouble("lat"),
                            rs.getDouble("lng"),
                            rs.getBoolean("park_warning"),
                            rs.getObject("protected_area_id", Long.class),
                            checkedAt == null ? null : checkedAt.toInstant());
                },
                spotId);
    }

    private DetailRow detailRow(long spotId) {
        return jdbc.queryForObject(
                "SELECT reporter_id, description, has_water, has_toilet, signal_level, ground_type"
                        + " FROM bakji_detail WHERE spot_id = ?",
                (rs, rowNum) -> new DetailRow(
                        rs.getLong("reporter_id"),
                        rs.getString("description"),
                        rs.getBoolean("has_water"),
                        rs.getBoolean("has_toilet"),
                        rs.getString("signal_level"),
                        rs.getString("ground_type")),
                spotId);
    }

    private record SpotRow(
            String type,
            String status,
            String name,
            double lat,
            double lng,
            boolean parkWarning,
            Long protectedAreaId,
            Instant areaCheckedAt) {}

    private record DetailRow(
            long reporterId,
            String description,
            boolean hasWater,
            boolean hasToilet,
            String signalLevel,
            String groundType) {}
}
