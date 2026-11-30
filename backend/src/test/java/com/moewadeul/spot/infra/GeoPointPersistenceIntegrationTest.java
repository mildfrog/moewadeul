package com.moewadeul.spot.infra;

import static com.moewadeul.common.testsupport.SpotFixture.aSpot;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.common.testsupport.SpotFixture;
import com.moewadeul.spot.domain.GeoPoint;
import com.moewadeul.spot.domain.ParkAreaJudgement;
import com.moewadeul.spot.domain.Spot;
import com.moewadeul.spot.domain.SpotRepository;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class GeoPointPersistenceIntegrationTest {

    private static final double SEOUL_LATITUDE = 37.5665;
    private static final double SEOUL_LONGITUDE = 126.978;
    private static final int WGS84_SRID = 4326;

    @Autowired
    private SpotFixture spotFixture;

    @Autowired
    private SpotRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("[ADR-001] JPA로 저장한 좌표를 MySQL이 같은 위도·경도로 읽는다")
    void coordinateSavedByJpaIsReadBackByMySqlWithSameLatitudeAndLongitude() {
        // given
        Instant now = MutableClock.DEFAULT_INSTANT;
        Spot spot =
                Spot.bakji("서울시청", new GeoPoint(SEOUL_LATITUDE, SEOUL_LONGITUDE), ParkAreaJudgement.outside(now), now);

        // when
        long id = repository.save(spot).getId();
        StoredLocation stored = jdbcTemplate.queryForObject(
                "SELECT ST_Latitude(location) AS latitude, ST_Longitude(location) AS longitude,"
                        + " ST_SRID(location) AS srid, ST_AsText(location) AS wkt FROM spot WHERE id = ?",
                (rs, rowNum) -> new StoredLocation(
                        rs.getDouble("latitude"), rs.getDouble("longitude"), rs.getInt("srid"), rs.getString("wkt")),
                id);

        // then
        assertThat(stored.latitude()).isCloseTo(SEOUL_LATITUDE, within(1e-9));
        assertThat(stored.longitude()).isCloseTo(SEOUL_LONGITUDE, within(1e-9));
        assertThat(stored.srid()).isEqualTo(WGS84_SRID);
        // SRID 4326 좌표의 WKT는 위도, 경도 순서다.
        assertThat(stored.wkt()).isEqualTo("POINT(37.5665 126.978)");
    }

    @Test
    @DisplayName("[ADR-001] MySQL에 위도·경도 순서로 넣은 좌표를 JPA가 같은 GeoPoint로 읽는다")
    void coordinateInsertedAsLatitudeLongitudeWktIsReadByJpaAsSameGeoPoint() {
        // given
        long id = spotFixture.insert(aSpot().type("CAMPSITE")
                .name("서울시청")
                .locationWkt("POINT(37.5665 126.978)", WGS84_SRID)
                .createdAt(MutableClock.DEFAULT_INSTANT));

        // when
        Spot found = repository.findById(id).orElseThrow();

        // then
        assertThat(found.getLocation()).isEqualTo(new GeoPoint(SEOUL_LATITUDE, SEOUL_LONGITUDE));
    }

    private record StoredLocation(double latitude, double longitude, int srid, String wkt) {}
}
