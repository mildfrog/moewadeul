package com.moewadeul.spot.map.presentation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.moewadeul.common.error.GlobalExceptionHandler;
import com.moewadeul.common.paging.PageSlice;
import com.moewadeul.common.security.SecurityConfig;
import com.moewadeul.common.trace.TraceIdFilter;
import com.moewadeul.spot.map.application.SpotAreaQuery;
import com.moewadeul.spot.map.application.SpotAreaResult;
import com.moewadeul.spot.map.application.SpotMapQueryService;
import com.moewadeul.spot.map.application.SpotNearbyItem;
import com.moewadeul.spot.map.application.SpotNearbyQuery;
import com.moewadeul.spot.map.application.SpotNearbyQueryService;
import com.moewadeul.spot.map.domain.SpotCluster;
import com.moewadeul.spot.map.domain.SpotMarker;
import com.moewadeul.spot.place.domain.SpotType;
import com.moewadeul.spot.publicspot.domain.PublicSpotSetting;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MockMvcTester.MockMvcRequestBuilder;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@WebMvcTest(SpotMapController.class)
@Import({GlobalExceptionHandler.class, TraceIdFilter.class, SecurityConfig.class})
class SpotMapControllerTest {

    private static final String PATH = "/api/spots";
    private static final String NEARBY_PATH = "/api/spots/nearby";

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private SpotMapQueryService spotMapQueryService;

    @MockitoBean
    private SpotNearbyQueryService spotNearbyQueryService;

    @Test
    @DisplayName("[F-03] 로그인하지 않은 사용자가 영역을 조회하면 200과 함께 마커 7개 필드와 빈 묶음 배열을 응답한다")
    void anonymousAreaQueryReturnsMarkers() {
        // given
        SpotMarker bakji = new SpotMarker(101L, SpotType.BAKJI, "능선 끝 평지", 37.71, 128.75, true, false);
        SpotMarker campsite = new SpotMarker(102L, SpotType.CAMPSITE, "숲속 야영장", 37.52, 127.81, false, true);
        when(spotMapQueryService.findInArea(any())).thenReturn(new SpotAreaResult(List.of(bakji, campsite), List.of()));

        // when
        MvcTestResult result = get(validParams());

        // then
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().isStrictlyEqualTo("""
                {
                  "markers": [
                    { "spotId": 101, "type": "BAKJI", "name": "능선 끝 평지", "lat": 37.71, "lng": 128.75,
                      "parkWarning": true, "closedNow": false },
                    { "spotId": 102, "type": "CAMPSITE", "name": "숲속 야영장", "lat": 37.52, "lng": 127.81,
                      "parkWarning": false, "closedNow": true }
                  ],
                  "clusters": []
                }
                """);
    }

    @Test
    @DisplayName("[F-03] 장소가 500개를 넘어 묶음으로 조회되면 빈 마커 배열과 묶음마다 평균 좌표와 장소 수를 응답한다")
    void areaQueryReturnsClusters() {
        // given
        SpotCluster north = new SpotCluster(37.91, 127.33, 42L);
        SpotCluster south = new SpotCluster(37.12, 127.05, 480L);
        when(spotMapQueryService.findInArea(any())).thenReturn(new SpotAreaResult(List.of(), List.of(south, north)));

        // when
        MvcTestResult result = get(validParams());

        // then
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().isStrictlyEqualTo("""
                {
                  "markers": [],
                  "clusters": [
                    { "lat": 37.12, "lng": 127.05, "count": 480 },
                    { "lat": 37.91, "lng": 127.33, "count": 42 }
                  ]
                }
                """);
    }

    @Test
    @DisplayName("[F-03][F-31] 쉼표로 구분한 유형과 필터 값, 휴장 제외를 조회 조건으로 바꿔 서비스에 넘긴다")
    void filtersAreParsedIntoQuery() {
        // given
        whenServiceReturnsEmpty();
        Map<String, String> params = validParams();
        params.put("types", "CAMPSITE,BAKJI");
        params.put("hasWater", "true");
        params.put("excludeWarning", "true");
        params.put("hideClosed", "true");

        // when
        MvcTestResult result = get(params);

        // then
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(capturedQuery())
                .isEqualTo(new SpotAreaQuery(
                        37.0,
                        127.0,
                        38.0,
                        128.0,
                        Set.of(SpotType.CAMPSITE, SpotType.BAKJI),
                        Set.of(),
                        true,
                        false,
                        true,
                        true));
    }

    @Test
    @DisplayName("[F-03] 같은 이름으로 여러 번 보낸 유형도 모두 조회 조건에 넣는다")
    void repeatedTypesAreParsedIntoQuery() {
        // given
        whenServiceReturnsEmpty();
        MockMvcRequestBuilder request = mvc.get().uri(PATH);
        validParams().forEach(request::param);

        // when
        MvcTestResult result =
                request.param("types", "FOREST").param("types", "BAKJI").exchange();

        // then
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(capturedQuery().types()).containsExactlyInAnyOrder(SpotType.FOREST, SpotType.BAKJI);
    }

    @Test
    @DisplayName("[F-03] 유형과 필터를 주지 않으면 모든 유형을 필터 없이 조회한다")
    void omittedFiltersDefaultToAllTypesWithoutFilters() {
        // given
        whenServiceReturnsEmpty();

        // when
        MvcTestResult result = get(validParams());

        // then
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(capturedQuery())
                .isEqualTo(new SpotAreaQuery(37.0, 127.0, 38.0, 128.0, Set.of(), Set.of(), false, false, false, false));
    }

    @Test
    @DisplayName("[F-03] 위도·경도 양 끝 값과 확대 수준 1·14는 받는다")
    void boundaryValuesAreAccepted() {
        // given
        whenServiceReturnsEmpty();
        Map<String, String> widest = params("-90", "-180", "90", "180", "1");
        Map<String, String> deepestZoom = params("-90", "-180", "90", "180", "14");

        // when
        MvcTestResult widestResult = get(widest);
        MvcTestResult deepestZoomResult = get(deepestZoom);

        // then
        assertThat(widestResult).hasStatus(HttpStatus.OK);
        assertThat(deepestZoomResult).hasStatus(HttpStatus.OK);
    }

    @ParameterizedTest
    @ValueSource(strings = {"swLat", "swLng", "neLat", "neLng", "zoom"})
    @DisplayName("[F-03] 영역 좌표나 확대 수준이 빠지면 그 필드 오류로 400 INVALID_INPUT을 응답하고 조회하지 않는다")
    void missingRequiredParameterReturnsFieldError(String name) {
        // given
        Map<String, String> params = validParams();
        params.remove(name);

        // when
        MvcTestResult result = get(params);

        // then
        assertInvalidInput(result, name);
    }

    @ParameterizedTest
    @CsvSource({
        "swLat, -90.1",
        "neLat, 90.1",
        "swLng, -180.1",
        "neLng, 180.1",
        "swLat, NaN",
        "zoom, 0",
        "zoom, 15",
        "zoom, 1.5",
        "swLat, abc"
    })
    @DisplayName("[F-03] 위도·경도·확대 수준이 범위를 벗어나거나 숫자가 아니면 그 필드 오류로 400 INVALID_INPUT을 응답한다")
    void outOfRangeParameterReturnsFieldError(String name, String value) {
        // given
        Map<String, String> params = validParams();
        params.put(name, value);

        // when
        MvcTestResult result = get(params);

        // then
        assertInvalidInput(result, name);
    }

    @ParameterizedTest
    @CsvSource({
        "38, 127, 38, 128, latitudeOrdered",
        "38.5, 127, 38, 128, latitudeOrdered",
        "37, 128, 38, 128, longitudeOrdered",
        "37, 128.5, 38, 128, longitudeOrdered"
    })
    @DisplayName("[F-03] 남서쪽 위도·경도가 북동쪽 값보다 작지 않으면 400 INVALID_INPUT을 응답하고 조회하지 않는다")
    void southWestNotBelowNorthEastReturnsFieldError(
            String swLat, String swLng, String neLat, String neLng, String field) {
        // when
        MvcTestResult result = get(params(swLat, swLng, neLat, neLng, "7"));

        // then
        assertInvalidInput(result, field);
    }

    @ParameterizedTest
    @CsvSource({"-90, 127, 90, 127.000001", "37, 127, 37.01, 128", "37, 127, 37.5, 132.01", "37, 127, 47.01, 128"})
    @DisplayName("[F-03][NFR-03] 긴 변이 짧은 변의 10배를 넘는 가늘고 긴 영역이면 400 INVALID_INPUT을 응답하고 조회하지 않는다")
    void tooNarrowAreaReturnsFieldError(String swLat, String swLng, String neLat, String neLng) {
        // when
        MvcTestResult result = get(params(swLat, swLng, neLat, neLng, "7"));

        // then
        assertInvalidInput(result, "areaProportioned");
    }

    @Test
    @DisplayName("[F-03][NFR-03] 긴 변이 짧은 변의 정확히 10배인 영역은 가로로 길든 세로로 길든 받는다")
    void areaWithSideRatioOfTenIsAccepted() {
        // given
        whenServiceReturnsEmpty();

        // when
        MvcTestResult wide = get(params("37", "127", "37.5", "132", "7"));
        MvcTestResult tall = get(params("37", "127", "42", "127.5", "7"));

        // then
        assertThat(wide).hasStatus(HttpStatus.OK);
        assertThat(tall).hasStatus(HttpStatus.OK);
    }

    @Test
    @DisplayName("[F-31] 쉼표로 구분한 입지를 영역 조회 조건에 넣는다")
    void settingsAreParsedIntoAreaQuery() {
        // given
        whenServiceReturnsEmpty();
        Map<String, String> params = validParams();
        params.put("settings", "VALLEY,BEACH");

        // when
        MvcTestResult result = get(params);

        // then
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(capturedQuery().settings())
                .containsExactlyInAnyOrder(PublicSpotSetting.VALLEY, PublicSpotSetting.BEACH);
    }

    @ParameterizedTest
    @ValueSource(strings = {"SEA", "valley", "VALLEY,,BEACH"})
    @DisplayName("[F-31] 모르는 입지나 빈 입지가 있으면 400 INVALID_INPUT을 응답하고 영역 조회를 하지 않는다")
    void unknownSettingReturnsInvalidInput(String settings) {
        // given
        Map<String, String> params = validParams();
        params.put("settings", settings);

        // when
        MvcTestResult result = get(params);

        // then
        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("INVALID_INPUT");
        assertThat(result)
                .bodyJson()
                .extractingPath("$.fieldErrors[?(@.field =~ /settings.*/)]")
                .asList()
                .isNotEmpty();
        verifyNoInteractions(spotMapQueryService);
    }

    @Test
    @DisplayName("[F-31] 쉼표로 구분한 입지를 반경 검색 조건에 넣는다")
    void settingsAreParsedIntoNearbyQuery() {
        // given
        whenNearbyServiceReturnsEmpty();
        Map<String, String> params = validNearbyParams();
        params.put("settings", "VALLEY,BEACH");

        // when
        MvcTestResult result = getNearby(params);

        // then
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(capturedNearbyQuery().settings())
                .containsExactlyInAnyOrder(PublicSpotSetting.VALLEY, PublicSpotSetting.BEACH);
    }

    @ParameterizedTest
    @ValueSource(strings = {"SEA", "valley", "VALLEY,,BEACH"})
    @DisplayName("[F-31] 모르는 입지나 빈 입지가 있으면 반경 검색도 400 INVALID_INPUT을 응답하고 조회하지 않는다")
    void unknownSettingReturnsInvalidInputForNearby(String settings) {
        // given
        Map<String, String> params = validNearbyParams();
        params.put("settings", settings);

        // when
        MvcTestResult result = getNearby(params);

        // then
        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("INVALID_INPUT");
        assertThat(result)
                .bodyJson()
                .extractingPath("$.fieldErrors[?(@.field =~ /settings.*/)]")
                .asList()
                .isNotEmpty();
        verifyNoInteractions(spotNearbyQueryService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"UNKNOWN", "campsite", "CAMPSITE,PARK", "CAMPSITE,,FOREST"})
    @DisplayName("[F-03] 모르는 유형이나 빈 유형이 있으면 400 INVALID_INPUT을 응답하고 조회하지 않는다")
    void unknownTypeReturnsInvalidInput(String types) {
        // given
        Map<String, String> params = validParams();
        params.put("types", types);

        // when
        MvcTestResult result = get(params);

        // then
        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("INVALID_INPUT");
        assertThat(result)
                .bodyJson()
                .extractingPath("$.fieldErrors[?(@.field =~ /types.*/)]")
                .asList()
                .isNotEmpty();
        verifyNoInteractions(spotMapQueryService);
    }

    @Test
    @DisplayName("[F-04] 로그인하지 않은 사용자가 CSRF 토큰 없이 반경 검색을 하면 200과 함께 장소 8개 필드와 페이지 정보를 응답한다")
    void anonymousNearbyQueryReturnsPage() {
        // given
        SpotNearbyItem campsite =
                new SpotNearbyItem(102L, SpotType.CAMPSITE, "숲속 야영장", 37.52, 127.01, false, true, 2.23);
        SpotNearbyItem bakji = new SpotNearbyItem(101L, SpotType.BAKJI, "능선 끝 평지", 37.61, 127.05, true, false, 12.5);
        when(spotNearbyQueryService.findNearby(any()))
                .thenReturn(new PageSlice<>(List.of(campsite, bakji), 0, 20, true));

        // when
        MvcTestResult result = getNearby(validNearbyParams());

        // then
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().isStrictlyEqualTo("""
                {
                  "content": [
                    { "spotId": 102, "type": "CAMPSITE", "name": "숲속 야영장", "lat": 37.52, "lng": 127.01,
                      "parkWarning": false, "closedNow": true, "distanceKm": 2.23 },
                    { "spotId": 101, "type": "BAKJI", "name": "능선 끝 평지", "lat": 37.61, "lng": 127.05,
                      "parkWarning": true, "closedNow": false, "distanceKm": 12.5 }
                  ],
                  "page": 0,
                  "size": 20,
                  "hasNext": true
                }
                """);
    }

    @Test
    @DisplayName("[F-04] 중심 좌표와 반경만 주면 모든 유형을 필터 없이 첫 페이지 20개로 조회한다")
    void omittedNearbyOptionsUseDefaults() {
        // given
        whenNearbyServiceReturnsEmpty();

        // when
        MvcTestResult result = getNearby(validNearbyParams());

        // then
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(capturedNearbyQuery())
                .isEqualTo(
                        new SpotNearbyQuery(37.5, 127.0, 10.0, Set.of(), Set.of(), false, false, false, false, 0, 20));
    }

    @Test
    @DisplayName("[F-04][F-31] 쉼표로 구분한 유형, 필터 값, 휴장 제외, 페이지 번호와 크기를 조회 조건으로 바꿔 서비스에 넘긴다")
    void nearbyFiltersAndPagingAreParsedIntoQuery() {
        // given
        whenNearbyServiceReturnsEmpty();
        Map<String, String> params = validNearbyParams();
        params.put("types", "CAMPSITE,BAKJI");
        params.put("hasToilet", "true");
        params.put("excludeWarning", "true");
        params.put("hideClosed", "true");
        params.put("page", "2");
        params.put("size", "50");

        // when
        MvcTestResult result = getNearby(params);

        // then
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(capturedNearbyQuery())
                .isEqualTo(new SpotNearbyQuery(
                        37.5,
                        127.0,
                        10.0,
                        Set.of(SpotType.CAMPSITE, SpotType.BAKJI),
                        Set.of(),
                        false,
                        true,
                        true,
                        true,
                        2,
                        50));
    }

    @Test
    @DisplayName("[F-04] 같은 이름으로 여러 번 보낸 유형도 모두 반경 검색 조건에 넣는다")
    void repeatedTypesAreParsedIntoNearbyQuery() {
        // given
        whenNearbyServiceReturnsEmpty();
        MockMvcRequestBuilder request = mvc.get().uri(NEARBY_PATH);
        validNearbyParams().forEach(request::param);

        // when
        MvcTestResult result =
                request.param("types", "FOREST").param("types", "BAKJI").exchange();

        // then
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(capturedNearbyQuery().types()).containsExactlyInAnyOrder(SpotType.FOREST, SpotType.BAKJI);
    }

    @Test
    @DisplayName("[F-04] 반경이 정확히 50km이면 받는다")
    void radiusOfFiftyKmIsAccepted() {
        // given
        whenNearbyServiceReturnsEmpty();
        Map<String, String> params = validNearbyParams();
        params.put("radiusKm", "50");

        // when
        MvcTestResult result = getNearby(params);

        // then
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(capturedNearbyQuery().radiusKm()).isEqualTo(50.0);
    }

    @Test
    @DisplayName("[F-04] 반경이 50km를 넘으면 400 SPOT_RADIUS_TOO_LARGE를 응답하고 조회하지 않는다")
    void radiusOverFiftyKmReturnsRadiusTooLarge() {
        // given
        Map<String, String> params = validNearbyParams();
        params.put("radiusKm", "50.1");

        // when
        MvcTestResult result = getNearby(params);

        // then
        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("SPOT_RADIUS_TOO_LARGE");
        verifyNoInteractions(spotNearbyQueryService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"lat", "lng", "radiusKm"})
    @DisplayName("[F-04] 중심 좌표나 반경이 빠지면 그 필드 오류로 400 INVALID_INPUT을 응답하고 조회하지 않는다")
    void missingNearbyParameterReturnsFieldError(String name) {
        // given
        Map<String, String> params = validNearbyParams();
        params.remove(name);

        // when
        MvcTestResult result = getNearby(params);

        // then
        assertNearbyInvalidInput(result, name);
    }

    @ParameterizedTest
    @CsvSource({
        "radiusKm, 0",
        "radiusKm, -1",
        "radiusKm, abc",
        "lat, 90.1",
        "lat, -90.1",
        "lng, 180.1",
        "lng, -180.1",
        "lat, abc",
        "page, -1",
        "page, abc",
        "size, 0",
        "size, 51"
    })
    @DisplayName("[F-04] 반경·좌표·페이지 값이 범위를 벗어나거나 숫자가 아니면 그 필드 오류로 400 INVALID_INPUT을 응답한다")
    void outOfRangeNearbyParameterReturnsFieldError(String name, String value) {
        // given
        Map<String, String> params = validNearbyParams();
        params.put(name, value);

        // when
        MvcTestResult result = getNearby(params);

        // then
        assertNearbyInvalidInput(result, name);
    }

    @ParameterizedTest
    @ValueSource(strings = {"UNKNOWN", "campsite", "CAMPSITE,PARK", "CAMPSITE,,FOREST"})
    @DisplayName("[F-04] 반경 검색에 모르는 유형이나 빈 유형이 있으면 400 INVALID_INPUT을 응답하고 조회하지 않는다")
    void unknownTypeReturnsInvalidInputForNearby(String types) {
        // given
        Map<String, String> params = validNearbyParams();
        params.put("types", types);

        // when
        MvcTestResult result = getNearby(params);

        // then
        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("INVALID_INPUT");
        assertThat(result)
                .bodyJson()
                .extractingPath("$.fieldErrors[?(@.field =~ /types.*/)]")
                .asList()
                .isNotEmpty();
        verifyNoInteractions(spotNearbyQueryService);
    }

    private void assertInvalidInput(MvcTestResult result, String field) {
        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("INVALID_INPUT");
        assertThat(result)
                .bodyJson()
                .extractingPath("$.fieldErrors[?(@.field=='" + field + "')]")
                .asList()
                .isNotEmpty();
        verifyNoInteractions(spotMapQueryService);
    }

    private void whenServiceReturnsEmpty() {
        when(spotMapQueryService.findInArea(any())).thenReturn(new SpotAreaResult(List.of(), List.of()));
    }

    private SpotAreaQuery capturedQuery() {
        ArgumentCaptor<SpotAreaQuery> captor = ArgumentCaptor.forClass(SpotAreaQuery.class);
        verify(spotMapQueryService).findInArea(captor.capture());
        return captor.getValue();
    }

    private MvcTestResult get(Map<String, String> params) {
        MockMvcRequestBuilder request = mvc.get().uri(PATH);
        params.forEach(request::param);
        return request.exchange();
    }

    private static Map<String, String> validParams() {
        return params("37", "127", "38", "128", "7");
    }

    private static Map<String, String> params(String swLat, String swLng, String neLat, String neLng, String zoom) {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("swLat", swLat);
        params.put("swLng", swLng);
        params.put("neLat", neLat);
        params.put("neLng", neLng);
        params.put("zoom", zoom);
        return params;
    }

    private void assertNearbyInvalidInput(MvcTestResult result, String field) {
        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("INVALID_INPUT");
        assertThat(result)
                .bodyJson()
                .extractingPath("$.fieldErrors[?(@.field=='" + field + "')]")
                .asList()
                .isNotEmpty();
        verifyNoInteractions(spotNearbyQueryService);
    }

    private void whenNearbyServiceReturnsEmpty() {
        when(spotNearbyQueryService.findNearby(any())).thenReturn(new PageSlice<>(List.of(), 0, 20, false));
    }

    private SpotNearbyQuery capturedNearbyQuery() {
        ArgumentCaptor<SpotNearbyQuery> captor = ArgumentCaptor.forClass(SpotNearbyQuery.class);
        verify(spotNearbyQueryService).findNearby(captor.capture());
        return captor.getValue();
    }

    private MvcTestResult getNearby(Map<String, String> params) {
        MockMvcRequestBuilder request = mvc.get().uri(NEARBY_PATH);
        params.forEach(request::param);
        return request.exchange();
    }

    private static Map<String, String> validNearbyParams() {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("lat", "37.5");
        params.put("lng", "127");
        params.put("radiusKm", "10");
        return params;
    }
}
