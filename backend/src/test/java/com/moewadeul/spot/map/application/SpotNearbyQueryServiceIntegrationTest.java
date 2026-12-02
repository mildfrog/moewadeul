package com.moewadeul.spot.map.application;

import static com.moewadeul.common.testsupport.BakjiDetailFixture.aBakjiDetail;
import static com.moewadeul.common.testsupport.PublicSpotDetailFixture.aPublicSpotDetail;
import static com.moewadeul.common.testsupport.SpotFixture.aSpot;
import static com.moewadeul.member.account.domain.MemberBuilder.aMember;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.assertj.core.api.Assertions.within;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.paging.PageSlice;
import com.moewadeul.common.testsupport.BakjiDetailFixture;
import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MemberFixture;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.common.testsupport.PublicSpotDetailFixture;
import com.moewadeul.common.testsupport.SpotFixture;
import com.moewadeul.common.testsupport.TestSequence;
import com.moewadeul.member.account.domain.MemberStatus;
import com.moewadeul.spot.place.domain.SpotErrorCode;
import com.moewadeul.spot.place.domain.SpotType;
import com.moewadeul.spot.publicspot.domain.PublicSpotSetting;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class SpotNearbyQueryServiceIntegrationTest {

    private static final Coordinate CENTER = new Coordinate(37.5665, 126.978);
    private static final double RADIUS_KM = 10;

    private static final Coordinate NORTH_2_KM = new Coordinate(37.5845, 126.978);
    private static final Coordinate EAST_5_KM = new Coordinate(37.5665, 127.0347);
    private static final Coordinate SOUTH_8_KM = new Coordinate(37.4946, 126.978);
    private static final Coordinate NORTH_12_KM = new Coordinate(37.6744, 126.978);

    private static final Coordinate NORTH_9_8_KM = new Coordinate(37.6546, 126.978);
    private static final Coordinate SOUTH_9_8_KM = new Coordinate(37.4784, 126.978);
    private static final Coordinate EAST_9_8_KM = new Coordinate(37.5665, 127.0891);
    private static final Coordinate WEST_9_8_KM = new Coordinate(37.5665, 126.8669);
    private static final Coordinate EAST_10_2_KM = new Coordinate(37.5665, 127.0936);

    @Autowired
    private BakjiDetailFixture bakjiDetailFixture;

    @Autowired
    private PublicSpotDetailFixture publicSpotDetailFixture;

    @Autowired
    private MemberFixture memberFixture;

    @Autowired
    private SpotFixture spotFixture;

    @Autowired
    private SpotNearbyQueryService spotNearbyQueryService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private MutableClock clock;

    @Test
    @DisplayName("[F-04] 반경 안의 장소만 가까운 순서로 찾고, 거리를 km로 함께 돌려준다")
    void findsOnlySpotsInsideRadiusOrderedByDistance() {
        // given
        long southId = insertSpot("CAMPSITE", "남쪽 8km 야영장", SOUTH_8_KM);
        long northId = insertSpot("FOREST", "북쪽 2km 휴양림", NORTH_2_KM);
        insertSpot("CAMPSITE", "북쪽 12km 야영장", NORTH_12_KM);
        long eastId = insertSpot("CAMPSITE", "동쪽 5km 야영장", EAST_5_KM);

        // when
        PageSlice<SpotNearbyItem> result = spotNearbyQueryService.findNearby(query(CENTER, RADIUS_KM));

        // then
        assertThat(result.content()).extracting(SpotNearbyItem::spotId).containsExactly(northId, eastId, southId);
        assertThat(result.content())
                .extracting(SpotNearbyItem::distanceKm)
                .satisfiesExactly(
                        km -> assertThat(km).isCloseTo(2.0015, within(0.01)),
                        km -> assertThat(km).isCloseTo(4.9974, within(0.01)),
                        km -> assertThat(km).isCloseTo(7.9949, within(0.01)));
        SpotNearbyItem nearest = result.content().getFirst();
        assertThat(nearest.type()).isEqualTo(SpotType.FOREST);
        assertThat(nearest.name()).isEqualTo("북쪽 2km 휴양림");
        assertThat(nearest.lat()).isCloseTo(NORTH_2_KM.lat(), within(1e-9));
        assertThat(nearest.lng()).isCloseTo(NORTH_2_KM.lng(), within(1e-9));
        assertThat(nearest.parkWarning()).isFalse();
        assertThat(nearest.closedNow()).isFalse();
        assertThat(result.page()).isZero();
        assertThat(result.size()).isEqualTo(20);
        assertThat(result.hasNext()).isFalse();
    }

    @Test
    @DisplayName("[F-04] 동서남북 반경 경계 근처의 장소는 모두 찾고, 경계 바로 밖의 장소는 뺀다")
    void includesSpotsNearRadiusInEveryDirectionAndExcludesSpotJustOutside() {
        // given
        long northId = insertSpot("CAMPSITE", "북쪽 경계 근처", NORTH_9_8_KM);
        long southId = insertSpot("CAMPSITE", "남쪽 경계 근처", SOUTH_9_8_KM);
        long eastId = insertSpot("CAMPSITE", "동쪽 경계 근처", EAST_9_8_KM);
        long westId = insertSpot("CAMPSITE", "서쪽 경계 근처", WEST_9_8_KM);
        insertSpot("CAMPSITE", "동쪽 경계 밖", EAST_10_2_KM);

        // when
        PageSlice<SpotNearbyItem> result = spotNearbyQueryService.findNearby(query(CENTER, RADIUS_KM));

        // then
        assertThat(result.content())
                .extracting(SpotNearbyItem::spotId)
                .containsExactlyInAnyOrder(northId, southId, eastId, westId);
    }

    @Test
    @DisplayName("[F-04] 중심과 장소의 위도·경도를 서로 바꿔 읽지 않는다")
    void doesNotSwapLatitudeAndLongitude() {
        // given
        Coordinate center = new Coordinate(37.5, 37.6);
        long centerSpotId = insertSpot("CAMPSITE", "중심 야영장", center);
        insertSpot("CAMPSITE", "좌표를 맞바꾼 야영장", new Coordinate(37.6, 37.5));

        // when
        PageSlice<SpotNearbyItem> result = spotNearbyQueryService.findNearby(query(center, 5));

        // then
        assertThat(result.content()).extracting(SpotNearbyItem::spotId).containsExactly(centerSpotId);
        assertThat(result.content().getFirst().lat()).isCloseTo(37.5, within(1e-9));
        assertThat(result.content().getFirst().lng()).isCloseTo(37.6, within(1e-9));
        assertThat(result.content().getFirst().distanceKm()).isZero();
    }

    @Test
    @DisplayName("[F-04] 숨김, 검토 대기, 삭제 상태의 장소는 반경 검색에 나오지 않는다")
    void excludesSpotsThatAreNotActive() {
        // given
        long activeId = insertSpot("CAMPSITE", "ACTIVE", false, NORTH_2_KM);
        insertSpot("CAMPSITE", "HIDDEN", false, NORTH_2_KM);
        insertSpot("BAKJI", "PENDING_REVIEW", false, NORTH_2_KM);
        insertSpot("CAMPSITE", "DELETED", false, NORTH_2_KM);

        // when
        PageSlice<SpotNearbyItem> result = spotNearbyQueryService.findNearby(query(CENTER, RADIUS_KM));

        // then
        assertThat(result.content()).extracting(SpotNearbyItem::spotId).containsExactly(activeId);
    }

    @Test
    @DisplayName("[F-04] 유형을 지정하면 그 유형의 장소만 찾고, 지정하지 않으면 모든 유형을 찾는다")
    void filtersByTypesOnlyWhenTypesAreGiven() {
        // given
        long campsiteId = insertSpot("CAMPSITE", "야영장", NORTH_2_KM);
        long forestId = insertSpot("FOREST", "휴양림", EAST_5_KM);
        long bakjiId = insertSpot("BAKJI", "박지", SOUTH_8_KM);

        // when
        PageSlice<SpotNearbyItem> filtered = spotNearbyQueryService.findNearby(
                query(CENTER, RADIUS_KM, Set.of(SpotType.FOREST, SpotType.BAKJI), false, false, false, 0, 20));
        PageSlice<SpotNearbyItem> all = spotNearbyQueryService.findNearby(query(CENTER, RADIUS_KM));

        // then
        assertThat(filtered.content()).extracting(SpotNearbyItem::spotId).containsExactly(forestId, bakjiId);
        assertThat(all.content()).extracting(SpotNearbyItem::spotId).containsExactly(campsiteId, forestId, bakjiId);
    }

    @Test
    @DisplayName("[F-31] 입지를 지정하면 그 입지가 하나라도 맞는 야영장만 찾고, 지정하지 않으면 모두 찾는다")
    void filtersBySettingsOnlyWhenSettingsAreGiven() {
        // given
        long valleyId = insertCampsiteWithSettings("계곡 야영장", NORTH_2_KM, "VALLEY");
        long beachId = insertCampsiteWithSettings("해변 야영장", EAST_5_KM, "BEACH");
        long multiId = insertCampsiteWithSettings("산 호수 야영장", SOUTH_8_KM, "MOUNTAIN", "LAKE");
        long noSettingId = insertSpot("CAMPSITE", "입지 없는 야영장", NORTH_9_8_KM);
        long forestId = insertSpot("FOREST", "휴양림", SOUTH_9_8_KM);

        // when
        PageSlice<SpotNearbyItem> valley =
                spotNearbyQueryService.findNearby(querying(Set.of(PublicSpotSetting.VALLEY)));
        PageSlice<SpotNearbyItem> anyOf =
                spotNearbyQueryService.findNearby(querying(Set.of(PublicSpotSetting.BEACH, PublicSpotSetting.LAKE)));
        PageSlice<SpotNearbyItem> all = spotNearbyQueryService.findNearby(query(CENTER, RADIUS_KM));

        // then
        assertThat(valley.content()).extracting(SpotNearbyItem::spotId).containsExactly(valleyId);
        assertThat(anyOf.content()).extracting(SpotNearbyItem::spotId).containsExactly(beachId, multiId);
        assertThat(all.content())
                .extracting(SpotNearbyItem::spotId)
                .startsWith(valleyId, beachId, multiId)
                .containsExactlyInAnyOrder(valleyId, beachId, multiId, noSettingId, forestId);
    }

    @Test
    @DisplayName("[F-04] 공원 경계 경고가 붙은 장소는 경고 표시와 함께 나오고, 경고 제외를 켜면 빠진다")
    void reportsParkWarningAndExcludesWarnedSpotsOnRequest() {
        // given
        long warnedId = insertSpot("BAKJI", "ACTIVE", true, NORTH_2_KM);
        long plainId = insertSpot("BAKJI", "ACTIVE", false, EAST_5_KM);

        // when
        PageSlice<SpotNearbyItem> withWarned = spotNearbyQueryService.findNearby(query(CENTER, RADIUS_KM));
        PageSlice<SpotNearbyItem> withoutWarned =
                spotNearbyQueryService.findNearby(query(CENTER, RADIUS_KM, Set.of(), false, false, true, 0, 20));

        // then
        assertThat(withWarned.content())
                .extracting(SpotNearbyItem::spotId, SpotNearbyItem::parkWarning)
                .containsExactly(tuple(warnedId, true), tuple(plainId, false));
        assertThat(withoutWarned.content()).extracting(SpotNearbyItem::spotId).containsExactly(plainId);
    }

    @Test
    @DisplayName("[F-04] 물·화장실 필터는 해당 시설이 있는 박지만 남기고, 야영장과 휴양림은 시설과 상관없이 남긴다")
    void facilityFiltersApplyOnlyToBakji() {
        // given
        long reporterId =
                memberFixture.save(aMember().status(MemberStatus.ACTIVE)).getId();
        long campsiteId = insertSpot("CAMPSITE", "야영장", NORTH_2_KM);
        long forestId = insertSpot("FOREST", "휴양림", NORTH_2_KM);
        long waterOnlyId = insertBakji(reporterId, true, false);
        long toiletOnlyId = insertBakji(reporterId, false, true);
        long bothId = insertBakji(reporterId, true, true);
        long noneId = insertBakji(reporterId, false, false);

        // when
        PageSlice<SpotNearbyItem> water =
                spotNearbyQueryService.findNearby(query(CENTER, RADIUS_KM, Set.of(), true, false, false, 0, 20));
        PageSlice<SpotNearbyItem> toilet =
                spotNearbyQueryService.findNearby(query(CENTER, RADIUS_KM, Set.of(), false, true, false, 0, 20));
        PageSlice<SpotNearbyItem> both =
                spotNearbyQueryService.findNearby(query(CENTER, RADIUS_KM, Set.of(), true, true, false, 0, 20));
        PageSlice<SpotNearbyItem> none = spotNearbyQueryService.findNearby(query(CENTER, RADIUS_KM));

        // then
        assertThat(water.content())
                .extracting(SpotNearbyItem::spotId)
                .containsExactly(campsiteId, forestId, waterOnlyId, bothId);
        assertThat(toilet.content())
                .extracting(SpotNearbyItem::spotId)
                .containsExactly(campsiteId, forestId, toiletOnlyId, bothId);
        assertThat(both.content()).extracting(SpotNearbyItem::spotId).containsExactly(campsiteId, forestId, bothId);
        assertThat(none.content())
                .extracting(SpotNearbyItem::spotId)
                .containsExactly(campsiteId, forestId, waterOnlyId, toiletOnlyId, bothId, noneId);
    }

    @Test
    @DisplayName("[F-04] 휴장 중인 야영장도 반경 검색에서 빼지 않고 휴장으로 표시하며, 박지는 휴장으로 보지 않는다")
    void keepsClosedSpotsAndMarksThemClosed() {
        // given
        clock.setInstant(Instant.parse("2026-10-31T15:30:00Z"));
        long reporterId =
                memberFixture.save(aMember().status(MemberStatus.ACTIVE)).getId();
        long closedId = insertSpot("CAMPSITE", "휴장 기간 중 야영장", NORTH_2_KM);
        insertPublicDetail(
                closedId, "GOCAMPING", "OPERATING", LocalDate.parse("2026-11-01"), LocalDate.parse("2027-03-31"));
        long operatingId = insertSpot("FOREST", "운영 중 휴양림", NORTH_2_KM);
        insertPublicDetail(operatingId, "FOREST", "OPERATING", null, null);
        long bakjiId = insertBakji(reporterId, true, true);

        // when
        PageSlice<SpotNearbyItem> result = spotNearbyQueryService.findNearby(query(CENTER, RADIUS_KM));

        // then
        assertThat(result.content())
                .extracting(SpotNearbyItem::spotId, SpotNearbyItem::closedNow)
                .containsExactly(tuple(closedId, true), tuple(operatingId, false), tuple(bakjiId, false));
    }

    @Test
    @DisplayName("[F-31] 반경 검색도 휴장 제외를 켜면 휴장 중인 장소를 빼고, 박지와 운영 중인 장소는 남긴다")
    void hideClosedExcludesClosedSpotsFromNearby() {
        // given
        clock.setInstant(Instant.parse("2026-10-31T15:30:00Z"));
        long reporterId =
                memberFixture.save(aMember().status(MemberStatus.ACTIVE)).getId();
        long closedId = insertSpot("CAMPSITE", "휴장 기간 중 야영장", NORTH_2_KM);
        insertPublicDetail(
                closedId, "GOCAMPING", "OPERATING", LocalDate.parse("2026-11-01"), LocalDate.parse("2027-03-31"));
        long closedStatusId = insertSpot("FOREST", "휴장 상태 휴양림", NORTH_2_KM);
        insertPublicDetail(closedStatusId, "FOREST", "TEMPORARILY_CLOSED", null, null);
        long operatingId = insertSpot("FOREST", "운영 중 휴양림", NORTH_2_KM);
        insertPublicDetail(operatingId, "FOREST", "OPERATING", null, null);
        long bakjiId = insertBakji(reporterId, true, true);

        // when
        PageSlice<SpotNearbyItem> result = spotNearbyQueryService.findNearby(hidingClosed(CENTER, RADIUS_KM));

        // then
        assertThat(result.content()).extracting(SpotNearbyItem::spotId).containsExactly(operatingId, bakjiId);
    }

    @Test
    @DisplayName("[F-04] 페이지 크기 2로 장소 3곳을 나누면 첫 페이지에 가까운 두 곳, 다음 페이지에 먼 한 곳이 나오고, 거리가 같으면 ID 순서다")
    void pagesByDistanceThenId() {
        // given
        long farId = insertSpot("CAMPSITE", "먼 야영장", SOUTH_8_KM);
        long firstNearId = insertSpot("CAMPSITE", "가까운 야영장 1", NORTH_2_KM);
        long secondNearId = insertSpot("CAMPSITE", "가까운 야영장 2", NORTH_2_KM);

        // when
        PageSlice<SpotNearbyItem> first =
                spotNearbyQueryService.findNearby(query(CENTER, RADIUS_KM, Set.of(), false, false, false, 0, 2));
        PageSlice<SpotNearbyItem> second =
                spotNearbyQueryService.findNearby(query(CENTER, RADIUS_KM, Set.of(), false, false, false, 1, 2));

        // then
        assertThat(first.content()).extracting(SpotNearbyItem::spotId).containsExactly(firstNearId, secondNearId);
        assertThat(first.page()).isZero();
        assertThat(first.size()).isEqualTo(2);
        assertThat(first.hasNext()).isTrue();
        assertThat(second.content()).extracting(SpotNearbyItem::spotId).containsExactly(farId);
        assertThat(second.page()).isEqualTo(1);
        assertThat(second.hasNext()).isFalse();
    }

    @Test
    @DisplayName("[F-04] 가까운 장소가 한 페이지보다 적으면 서버가 반경을 넓혀 요청한 반경 끝의 장소까지 거리순으로 찾는다")
    void findsFarSpotsInOrderWhenFewSpotsAreNearby() {
        // given
        long nearId = insertSpot("CAMPSITE", "북쪽 0.5km 야영장", new Coordinate(37.5710, 126.978));
        long middleId = insertSpot("CAMPSITE", "북쪽 3km 야영장", new Coordinate(37.5935, 126.978));
        long farId = insertSpot("CAMPSITE", "북쪽 30km 야영장", new Coordinate(37.8363, 126.978));

        // when
        PageSlice<SpotNearbyItem> result =
                spotNearbyQueryService.findNearby(query(CENTER, SpotNearbyQuery.MAX_RADIUS_KM));

        // then
        assertThat(result.content()).extracting(SpotNearbyItem::spotId).containsExactly(nearId, middleId, farId);
        assertThat(result.hasNext()).isFalse();
    }

    @Test
    @DisplayName("[F-04] 페이지를 넘겨 읽은 결과를 이으면 반경 안 장소 전체를 거리순으로 한 번씩 읽은 것과 같다")
    void pagesAcrossExpandingRadiusMatchFullDistanceOrder() {
        // given
        List<Long> expected = new ArrayList<>();
        for (int i = 1; i <= 25; i++) {
            Coordinate at = new Coordinate(CENTER.lat() + 0.0027 * i, CENTER.lng());
            expected.add(insertSpot("CAMPSITE", "북쪽 " + i + "번째 야영장", at));
        }

        // when
        List<Long> actual = new ArrayList<>();
        List<Boolean> hasNexts = new ArrayList<>();
        for (int page = 0; page < 3; page++) {
            PageSlice<SpotNearbyItem> result = spotNearbyQueryService.findNearby(
                    query(CENTER, SpotNearbyQuery.MAX_RADIUS_KM, Set.of(), false, false, false, page, 10));
            result.content().forEach(item -> actual.add(item.spotId()));
            hasNexts.add(result.hasNext());
        }

        // then
        assertThat(actual).containsExactlyElementsOf(expected);
        assertThat(hasNexts).containsExactly(true, true, false);
    }

    @Test
    @DisplayName("[F-04] 유형 조건에 맞는 장소가 가까이 없으면, 서버가 조건을 건 채로 반경을 넓혀 먼 곳의 맞는 장소를 찾는다")
    void expandsRadiusWithFiltersApplied() {
        // given
        for (int i = 0; i < 25; i++) {
            insertSpot("CAMPSITE", "가까운 야영장 " + i, new Coordinate(CENTER.lat() + 0.0001 * i, CENTER.lng()));
        }
        long forestId = insertSpot("FOREST", "동쪽 5km 휴양림", EAST_5_KM);

        // when
        PageSlice<SpotNearbyItem> result = spotNearbyQueryService.findNearby(
                query(CENTER, RADIUS_KM, Set.of(SpotType.FOREST), false, false, false, 0, 20));

        // then
        assertThat(result.content()).extracting(SpotNearbyItem::spotId).containsExactly(forestId);
    }

    @Test
    @DisplayName("[F-04] 응답 거리는 MySQL ST_Distance_Sphere가 계산한 구면 거리와 같다")
    void distanceMatchesMySqlSphereDistance() {
        // given
        List<Long> ids = List.of(
                insertSpot("CAMPSITE", "북쪽 경계 근처", NORTH_9_8_KM),
                insertSpot("CAMPSITE", "동쪽 경계 근처", EAST_9_8_KM),
                insertSpot("CAMPSITE", "남쪽 8km", SOUTH_8_KM),
                insertSpot("CAMPSITE", "동쪽 5km", EAST_5_KM));

        // when
        PageSlice<SpotNearbyItem> result = spotNearbyQueryService.findNearby(query(CENTER, RADIUS_KM));

        // then
        assertThat(result.content()).hasSize(ids.size());
        for (SpotNearbyItem item : result.content()) {
            Double meters = jdbcTemplate.queryForObject(
                    "SELECT ST_Distance_Sphere(location, ST_SRID(POINT(?, ?), 4326)) FROM spot WHERE id = ?",
                    Double.class,
                    CENTER.lng(),
                    CENTER.lat(),
                    item.spotId());
            assertThat(item.distanceKm()).isEqualTo(Math.round(meters / 10.0) / 100.0);
        }
    }

    @Test
    @DisplayName("[F-04] 반경 50km는 허용해서 49km 떨어진 장소를 찾는다")
    void allowsMaximumRadius() {
        // given
        long farId = insertSpot("CAMPSITE", "북쪽 49km 야영장", new Coordinate(38.0072, 126.978));

        // when
        PageSlice<SpotNearbyItem> result =
                spotNearbyQueryService.findNearby(query(CENTER, SpotNearbyQuery.MAX_RADIUS_KM));

        // then
        assertThat(result.content())
                .extracting(SpotNearbyItem::spotId, SpotNearbyItem::distanceKm)
                .containsExactly(tuple(farId, 49.0));
    }

    @Test
    @DisplayName("[F-04] 반경이 50km를 넘으면 검색 조건을 만들 때 SPOT_RADIUS_TOO_LARGE로 거부한다")
    void rejectsRadiusOverMaximum() {
        assertThatThrownBy(() -> query(CENTER, 50.1))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        exception ->
                                assertThat(exception.getErrorCode()).isEqualTo(SpotErrorCode.SPOT_RADIUS_TOO_LARGE));
    }

    private static SpotNearbyQuery query(Coordinate center, double radiusKm) {
        return query(center, radiusKm, Set.of(), false, false, false, 0, 20);
    }

    private static SpotNearbyQuery querying(Set<PublicSpotSetting> settings) {
        return new SpotNearbyQuery(
                CENTER.lat(), CENTER.lng(), RADIUS_KM, Set.of(), settings, false, false, false, false, 0, 20);
    }

    private static SpotNearbyQuery hidingClosed(Coordinate center, double radiusKm) {
        return new SpotNearbyQuery(
                center.lat(), center.lng(), radiusKm, Set.of(), Set.of(), false, false, false, true, 0, 20);
    }

    private static SpotNearbyQuery query(
            Coordinate center,
            double radiusKm,
            Set<SpotType> types,
            boolean hasWater,
            boolean hasToilet,
            boolean excludeWarning,
            int page,
            int size) {
        return new SpotNearbyQuery(
                center.lat(),
                center.lng(),
                radiusKm,
                types,
                Set.of(),
                hasWater,
                hasToilet,
                excludeWarning,
                false,
                page,
                size);
    }

    private long insertSpot(String type, String name, Coordinate at) {
        return spotFixture.insert(aSpot().type(type).name(name).at(at.lat(), at.lng()));
    }

    private long insertSpot(String type, String status, boolean parkWarning, Coordinate at) {
        return spotFixture.insert(
                aSpot().type(type).status(status).parkWarning(parkWarning).at(at.lat(), at.lng()));
    }

    private long insertBakji(long reporterId, boolean hasWater, boolean hasToilet) {
        long spotId = insertSpot("BAKJI", TestSequence.unique("박지"), NORTH_2_KM);
        bakjiDetailFixture.insert(
                aBakjiDetail(spotId, reporterId).hasWater(hasWater).hasToilet(hasToilet));
        return spotId;
    }

    private void insertPublicDetail(
            long spotId, String source, String operatingStatus, LocalDate closedFrom, LocalDate closedUntil) {
        publicSpotDetailFixture.insert(aPublicSpotDetail(spotId)
                .source(source)
                .operatingStatus(operatingStatus)
                .closed(closedFrom, closedUntil));
    }

    private long insertCampsiteWithSettings(String name, Coordinate at, String... settings) {
        long spotId = insertSpot("CAMPSITE", name, at);
        insertPublicDetail(spotId, "GOCAMPING", null, null, null);
        publicSpotDetailFixture.insertSettings(spotId, settings);
        return spotId;
    }

    private record Coordinate(double lat, double lng) {}
}
