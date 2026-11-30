package com.moewadeul.spot.api.map;

import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.moewadeul.common.testsupport.BakjiDetailFixture.aBakjiDetail;
import static com.moewadeul.common.testsupport.BasecampFixture.aBasecamp;
import static com.moewadeul.common.testsupport.PublicSpotDetailFixture.aPublicSpotDetail;
import static com.moewadeul.common.testsupport.SpotFixture.aSpot;
import static com.moewadeul.member.domain.MemberBuilder.aMember;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.moewadeul.common.testsupport.BakjiConfirmationFixture;
import com.moewadeul.common.testsupport.BakjiDetailFixture;
import com.moewadeul.common.testsupport.BasecampFixture;
import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MemberFixture;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.common.testsupport.PublicSpotDetailFixture;
import com.moewadeul.common.testsupport.SpotFixture;
import com.moewadeul.common.trace.TraceIdFilter;
import com.moewadeul.member.domain.MemberStatus;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@IntegrationTest
@AutoConfigureMockMvc
class SpotApiIntegrationTest {

    private static final String PATH = "/api/spots";
    private static final String NEARBY_PATH = "/api/spots/nearby";

    @Autowired
    private PublicSpotDetailFixture publicSpotDetailFixture;

    @Autowired
    private BakjiDetailFixture bakjiDetailFixture;

    @Autowired
    private BakjiConfirmationFixture bakjiConfirmationFixture;

    @Autowired
    private BasecampFixture basecampFixture;

    @Autowired
    private SpotFixture spotFixture;

    @Autowired
    private MemberFixture memberFixture;

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private WireMockServer wireMock;

    @Test
    @DisplayName("[F-03] 로그인하지 않은 사용자가 CSRF 토큰 없이 영역을 조회하면 영역 안 장소만 마커로 받고, 휴장 중인 야영장도 숨기지 않는다")
    void anonymousReadsMarkersInsideArea() {
        // given
        long insideId = insertCampsite("영역 안 야영장", 37.5, 127.5);
        insertPublicDetail(insideId, "GC-INSIDE", LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));
        long outsideId = insertCampsite("영역 밖 야영장", 35.1, 129.0);
        insertPublicDetail(outsideId, "GC-OUTSIDE", null, null);

        // when
        MvcTestResult result = mvc.get()
                .uri(PATH)
                .param("swLat", "37")
                .param("swLng", "127")
                .param("neLat", "38")
                .param("neLng", "128")
                .param("zoom", "7")
                .exchange();

        // then
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().extractingPath("$.markers").asList().hasSize(1);
        assertThat(result).bodyJson().extractingPath("$.markers[0].spotId").isEqualTo((int) insideId);
        assertThat(result).bodyJson().extractingPath("$.markers[0].type").isEqualTo("CAMPSITE");
        assertThat(result).bodyJson().extractingPath("$.markers[0].name").isEqualTo("영역 안 야영장");
        assertThat(result)
                .bodyJson()
                .extractingPath("$.markers[0].lat")
                .asNumber()
                .satisfies(lat -> assertThat(lat.doubleValue()).isCloseTo(37.5, within(1e-7)));
        assertThat(result)
                .bodyJson()
                .extractingPath("$.markers[0].lng")
                .asNumber()
                .satisfies(lng -> assertThat(lng.doubleValue()).isCloseTo(127.5, within(1e-7)));
        assertThat(result).bodyJson().extractingPath("$.markers[0].parkWarning").isEqualTo(false);
        assertThat(result).bodyJson().extractingPath("$.markers[0].closedNow").isEqualTo(true);
        assertThat(result).bodyJson().extractingPath("$.clusters").asList().isEmpty();
    }

    @Test
    @DisplayName("[F-03] 남서쪽 위도가 북동쪽 위도보다 크면 400 INVALID_INPUT과 필드 오류, traceId를 응답한다")
    void invalidAreaReturnsInvalidInputWithTraceId() {
        // when
        MvcTestResult result = mvc.get()
                .uri(PATH)
                .param("swLat", "38")
                .param("swLng", "127")
                .param("neLat", "37")
                .param("neLng", "128")
                .param("zoom", "7")
                .exchange();

        // then
        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("INVALID_INPUT");
        assertThat(result)
                .bodyJson()
                .extractingPath("$.fieldErrors[?(@.field=='latitudeOrdered')]")
                .asList()
                .isNotEmpty();
        assertThat(result)
                .bodyJson()
                .extractingPath("$.traceId")
                .isEqualTo(result.getResponse().getHeader(TraceIdFilter.HEADER));
        assertThat(result).bodyJson().extractingPath("$.traceId").asString().isNotBlank();
    }

    @Test
    @DisplayName("[F-04] 로그인하지 않은 사용자가 반경 검색을 하면 반경 안 장소만 가까운 순서와 거리로 받고, 휴장 중인 야영장도 숨기지 않는다")
    void anonymousReadsNearbySpotsInDistanceOrder() {
        // given
        long farId = insertCampsite("5km 야영장", 37.55, 127.0);
        insertPublicDetail(farId, "GC-FAR", null, null);
        long nearId = insertCampsite("1km 야영장", 37.51, 127.0);
        insertPublicDetail(nearId, "GC-NEAR", null, null);
        long closedId = insertCampsite("3km 휴장 야영장", 37.53, 127.0);
        insertPublicDetail(closedId, "GC-CLOSED", LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));
        long outsideId = insertCampsite("11km 야영장", 37.6, 127.0);
        insertPublicDetail(outsideId, "GC-OUTSIDE", null, null);

        // when
        MvcTestResult result = mvc.get()
                .uri(NEARBY_PATH)
                .param("lat", "37.5")
                .param("lng", "127.0")
                .param("radiusKm", "10")
                .exchange();

        // then
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().extractingPath("$.content").asList().hasSize(3);
        assertThat(result).bodyJson().extractingPath("$.content[0].spotId").isEqualTo((int) nearId);
        assertThat(result).bodyJson().extractingPath("$.content[1].spotId").isEqualTo((int) closedId);
        assertThat(result).bodyJson().extractingPath("$.content[2].spotId").isEqualTo((int) farId);
        assertDistanceKm(result, 0, 1.11);
        assertDistanceKm(result, 1, 3.34);
        assertDistanceKm(result, 2, 5.56);
        assertThat(result).bodyJson().extractingPath("$.content[0].type").isEqualTo("CAMPSITE");
        assertThat(result).bodyJson().extractingPath("$.content[0].name").isEqualTo("1km 야영장");
        assertThat(result).bodyJson().extractingPath("$.content[0].parkWarning").isEqualTo(false);
        assertThat(result).bodyJson().extractingPath("$.content[0].closedNow").isEqualTo(false);
        assertThat(result).bodyJson().extractingPath("$.content[1].closedNow").isEqualTo(true);
        assertThat(result).bodyJson().extractingPath("$.page").isEqualTo(0);
        assertThat(result).bodyJson().extractingPath("$.size").isEqualTo(20);
        assertThat(result).bodyJson().extractingPath("$.hasNext").isEqualTo(false);
    }

    @Test
    @DisplayName("[F-04] 반경 검색 결과가 페이지 크기보다 많으면 hasNext가 true이고, 다음 페이지에 남은 장소를 이어서 준다")
    void nearbyResultsArePaged() {
        // given
        long firstId = insertCampsite("첫째 야영장", 37.51, 127.0);
        insertPublicDetail(firstId, "GC-FIRST", null, null);
        long secondId = insertCampsite("둘째 야영장", 37.52, 127.0);
        insertPublicDetail(secondId, "GC-SECOND", null, null);
        long thirdId = insertCampsite("셋째 야영장", 37.53, 127.0);
        insertPublicDetail(thirdId, "GC-THIRD", null, null);

        // when
        MvcTestResult firstPage = mvc.get()
                .uri(NEARBY_PATH)
                .param("lat", "37.5")
                .param("lng", "127.0")
                .param("radiusKm", "10")
                .param("size", "2")
                .exchange();
        MvcTestResult secondPage = mvc.get()
                .uri(NEARBY_PATH)
                .param("lat", "37.5")
                .param("lng", "127.0")
                .param("radiusKm", "10")
                .param("page", "1")
                .param("size", "2")
                .exchange();

        // then
        assertThat(firstPage).hasStatus(HttpStatus.OK);
        assertThat(firstPage).bodyJson().extractingPath("$.content").asList().hasSize(2);
        assertThat(firstPage).bodyJson().extractingPath("$.content[0].spotId").isEqualTo((int) firstId);
        assertThat(firstPage).bodyJson().extractingPath("$.content[1].spotId").isEqualTo((int) secondId);
        assertThat(firstPage).bodyJson().extractingPath("$.page").isEqualTo(0);
        assertThat(firstPage).bodyJson().extractingPath("$.size").isEqualTo(2);
        assertThat(firstPage).bodyJson().extractingPath("$.hasNext").isEqualTo(true);
        assertThat(secondPage).hasStatus(HttpStatus.OK);
        assertThat(secondPage).bodyJson().extractingPath("$.content").asList().hasSize(1);
        assertThat(secondPage).bodyJson().extractingPath("$.content[0].spotId").isEqualTo((int) thirdId);
        assertThat(secondPage).bodyJson().extractingPath("$.page").isEqualTo(1);
        assertThat(secondPage).bodyJson().extractingPath("$.hasNext").isEqualTo(false);
    }

    @Test
    @DisplayName("[F-04] 반경이 50km를 넘으면 400 SPOT_RADIUS_TOO_LARGE와 traceId를 응답한다")
    void radiusOverFiftyKmReturnsRadiusTooLarge() {
        // when
        MvcTestResult result = mvc.get()
                .uri(NEARBY_PATH)
                .param("lat", "37.5")
                .param("lng", "127.0")
                .param("radiusKm", "51")
                .exchange();

        // then
        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("SPOT_RADIUS_TOO_LARGE");
        assertThat(result)
                .bodyJson()
                .extractingPath("$.traceId")
                .isEqualTo(result.getResponse().getHeader(TraceIdFilter.HEADER));
    }

    @Test
    @DisplayName("[F-05] 로그인하지 않은 사용자가 박지 상세를 조회하면 박지 상세와 확인 수, 제보자 닉네임을 받고 publicDetail은 null이다")
    void anonymousReadsBakjiDetail() {
        // given
        long reporterId = memberFixture
                .save(aMember().nickname("새벽능선").status(MemberStatus.ACTIVE))
                .getId();
        long spotId = insertBakji("능선 끝 평지", "ACTIVE", reporterId);
        insertConfirmation(
                spotId,
                memberFixture.save(aMember().status(MemberStatus.ACTIVE)).getId());
        insertConfirmation(
                spotId,
                memberFixture.save(aMember().status(MemberStatus.ACTIVE)).getId());

        // when
        MvcTestResult result = mvc.get().uri(PATH + "/" + spotId).exchange();

        // then
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().extractingPath("$.spotId").isEqualTo((int) spotId);
        assertThat(result).bodyJson().extractingPath("$.type").isEqualTo("BAKJI");
        assertThat(result).bodyJson().extractingPath("$.bakji.hasWater").isEqualTo(true);
        assertThat(result).bodyJson().extractingPath("$.bakji.hasToilet").isEqualTo(false);
        assertThat(result)
                .bodyJson()
                .extractingPath("$.bakji.confirmationCount")
                .isEqualTo(2);
        assertThat(result)
                .bodyJson()
                .extractingPath("$.bakji.reporter.memberId")
                .isEqualTo((int) reporterId);
        assertThat(result)
                .bodyJson()
                .extractingPath("$.bakji.reporter.nickname")
                .isEqualTo("새벽능선");
        assertThat(result).bodyJson().extractingPath("$.publicDetail").isNull();
        assertThat(result).bodyJson().extractingPath("$.parkWarning.warned").isEqualTo(false);
        assertThat(result).bodyJson().extractingPath("$.rating.count").isEqualTo(0);
        assertThat(result)
                .bodyJson()
                .extractingPath("$.recruitingBasecamps")
                .asList()
                .isEmpty();
    }

    @Test
    @DisplayName("[F-05] 로그인하지 않은 사용자도 장소 상세에서 모집 중인 베이스캠프를 받고, 연락 수단은 받지 않는다")
    void anonymousReadsRecruitingBasecampsWithoutContactInfo() {
        // given
        long reporterId =
                memberFixture.save(aMember().status(MemberStatus.ACTIVE)).getId();
        long spotId = insertBakji("모집 박지", "ACTIVE", reporterId);
        long basecampId = basecampFixture.insert(aBasecamp(reporterId, spotId)
                .title("주말 능선")
                .description("설명")
                .dates(LocalDate.of(2026, 11, 7), LocalDate.of(2026, 11, 8))
                .contactInfo("https://open.kakao.com/o/secret"));
        jdbc.update(
                "INSERT INTO basecamp_member (basecamp_id, member_id, role, status, joined_at, created_at, updated_at)"
                        + " VALUES (?, ?, 'LEADER', 'ACTIVE', NOW(6), NOW(6), NOW(6))",
                basecampId,
                reporterId);

        // when
        MvcTestResult result = mvc.get().uri(PATH + "/" + spotId).exchange();

        // then
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result)
                .bodyJson()
                .extractingPath("$.recruitingBasecamps[0].title")
                .isEqualTo("주말 능선");
        assertThat(result)
                .bodyJson()
                .extractingPath("$.recruitingBasecamps[0].headcount")
                .isEqualTo(1);
        assertThat(result)
                .bodyJson()
                .extractingPath("$.recruitingBasecamps[0]")
                .asMap()
                .doesNotContainKey("contactInfo");
        assertThat(result)
                .bodyJson()
                .extractingPath("$.expectedPeople")
                .asList()
                .isEmpty();
    }

    @Test
    @DisplayName("[F-05][F-09] 장소 상세 응답에는 weather 필드가 없고, 서버는 상세를 줄 때 기상청을 부르지 않는다")
    void detailHasNoWeatherField() {
        // given
        long reporterId =
                memberFixture.save(aMember().status(MemberStatus.ACTIVE)).getId();
        long spotId = insertBakji("날씨 없는 상세 박지", "ACTIVE", reporterId);

        // when
        MvcTestResult result = mvc.get().uri(PATH + "/" + spotId).exchange();

        // then
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().doesNotHavePath("$.weather");
        assertThat(result).bodyJson().extractingPath("$.name").isEqualTo("날씨 없는 상세 박지");
        assertThat(wireMock.getAllServeEvents()).isEmpty();
    }

    @Test
    @DisplayName("[F-09][NFR-05] 기상청 응답이 응답 대기 시간보다 늦어도 날씨 조회는 200으로 응답하고 weather가 null이다")
    void weatherRespondsWithNullWhenKmaIsSlow() {
        // given
        long reporterId =
                memberFixture.save(aMember().status(MemberStatus.ACTIVE)).getId();
        long spotId = insertBakji("날씨 지연 박지", "ACTIVE", reporterId);
        wireMock.stubFor(get(urlPathEqualTo("/1360000/VilageFcstInfoService_2.0/getVilageFcst"))
                .willReturn(okJson("{}").withFixedDelay(2_000)));

        // when
        MvcTestResult result = mvc.get().uri(PATH + "/" + spotId + "/weather").exchange();

        // then
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().isStrictlyEqualTo("""
                { "weather": null }
                """);
    }

    @Test
    @DisplayName("[F-05] 로그인하지 않은 사용자가 휴장 중인 야영장 상세를 조회하면 publicDetail과 closedNow true를 받고 bakji는 null이다")
    void anonymousReadsCampsiteDetail() {
        // given
        long spotId = insertCampsite("상세 야영장", 37.5, 127.5);
        insertPublicDetail(spotId, "GC-DETAIL", LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));

        // when
        MvcTestResult result = mvc.get().uri(PATH + "/" + spotId).exchange();

        // then
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().extractingPath("$.type").isEqualTo("CAMPSITE");
        assertThat(result).bodyJson().extractingPath("$.name").isEqualTo("상세 야영장");
        assertThat(result).bodyJson().extractingPath("$.bakji").isNull();
        assertThat(result).bodyJson().extractingPath("$.publicDetail.source").isEqualTo("GOCAMPING");
        assertThat(result)
                .bodyJson()
                .extractingPath("$.publicDetail.operatingStatus")
                .isEqualTo("OPERATING");
        assertThat(result)
                .bodyJson()
                .extractingPath("$.publicDetail.closedFrom")
                .isEqualTo("2026-10-01");
        assertThat(result).bodyJson().extractingPath("$.publicDetail.closedNow").isEqualTo(true);
        assertThat(result)
                .bodyJson()
                .extractingPath("$.publicDetail.facilities")
                .isNull();
    }

    @Test
    @DisplayName("[F-05] 숨김 상태인 장소의 상세를 조회하면 404 NOT_FOUND를 응답한다")
    void hiddenSpotReturnsNotFound() {
        // given
        long spotId = insertBakji(
                "숨긴 박지",
                "HIDDEN",
                memberFixture.save(aMember().status(MemberStatus.ACTIVE)).getId());

        // when
        MvcTestResult result = mvc.get().uri(PATH + "/" + spotId).exchange();

        // then
        assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("NOT_FOUND");
    }

    private static void assertDistanceKm(MvcTestResult result, int index, double expectedKm) {
        assertThat(result)
                .bodyJson()
                .extractingPath("$.content[" + index + "].distanceKm")
                .asNumber()
                .satisfies(distance -> assertThat(distance.doubleValue()).isCloseTo(expectedKm, within(0.011)));
    }

    private long insertCampsite(String name, double latitude, double longitude) {
        return spotFixture.insert(
                aSpot().type("CAMPSITE").name(name).at(latitude, longitude).createdAt(MutableClock.DEFAULT_INSTANT));
    }

    private void insertPublicDetail(long spotId, String externalId, LocalDate closedFrom, LocalDate closedUntil) {
        Instant now = MutableClock.DEFAULT_INSTANT;
        publicSpotDetailFixture.insert(aPublicSpotDetail(spotId)
                .externalId(externalId)
                .operatingStatus("OPERATING")
                .closed(closedFrom, closedUntil)
                .timestamps(now));
    }

    private long insertBakji(String name, String status, long reporterId) {
        Instant now = MutableClock.DEFAULT_INSTANT;
        long spotId = spotFixture.insert(
                aSpot().name(name).status(status).at(37.71, 128.75).createdAt(now));
        bakjiDetailFixture.insert(
                aBakjiDetail(spotId, reporterId).hasWater(true).createdAt(now));
        return spotId;
    }

    private void insertConfirmation(long spotId, long memberId) {
        bakjiConfirmationFixture.insert(spotId, memberId, MutableClock.DEFAULT_INSTANT);
    }
}
