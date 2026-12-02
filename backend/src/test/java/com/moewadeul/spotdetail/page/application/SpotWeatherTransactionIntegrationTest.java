package com.moewadeul.spotdetail.page.application;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.moewadeul.common.testsupport.SpotFixture.aSpot;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.common.testsupport.SpotFixture;
import com.moewadeul.common.testsupport.TestSequence;
import com.moewadeul.weather.forecast.application.SunQueryService;
import com.moewadeul.weather.forecast.application.WeatherQueryService;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@IntegrationTest
class SpotWeatherTransactionIntegrationTest {

    @Autowired
    private SpotFixture spotFixture;

    @Autowired
    private SpotWeatherQueryService spotWeatherQueryService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private WireMockServer wireMock;

    @Autowired
    private MutableClock clock;

    @MockitoSpyBean
    private WeatherQueryService weatherQueryService;

    @MockitoSpyBean
    private SunQueryService sunQueryService;

    @Test
    @DisplayName("[F-09][NFR-05] 장소 날씨를 조회할 때 기상청과 천문연을 부르는 동안에는 DB 트랜잭션이 열려 있지 않다")
    void callsExternalApisOutsideTransaction() {
        // given
        clock.setInstant(Instant.parse("2026-10-04T03:58:00Z"));
        long spotId = spotFixture.insert(
                aSpot().type("CAMPSITE").name(TestSequence.unique("야영장")).at(37.5665, 126.978));
        AtomicBoolean transactionDuringKma = new AtomicBoolean(true);
        AtomicBoolean transactionDuringKasi = new AtomicBoolean(true);
        stubAllSuccess();
        doAnswer(invocation -> {
                    transactionDuringKma.set(TransactionSynchronizationManager.isActualTransactionActive());
                    return invocation.callRealMethod();
                })
                .when(weatherQueryService)
                .forecast(anyInt(), anyInt(), anyDouble(), anyDouble());
        doAnswer(invocation -> {
                    transactionDuringKasi.set(TransactionSynchronizationManager.isActualTransactionActive());
                    return invocation.callRealMethod();
                })
                .when(sunQueryService)
                .sunTimes(anyDouble(), anyDouble(), any(LocalDate.class));

        // when
        spotWeatherQueryService.findWeather(spotId);

        // then
        verify(weatherQueryService).forecast(anyInt(), anyInt(), anyDouble(), anyDouble());
        verify(sunQueryService).sunTimes(anyDouble(), anyDouble(), any(LocalDate.class));
        assertThat(transactionDuringKma).isFalse();
        assertThat(transactionDuringKasi).isFalse();
    }

    private void stubAllSuccess() {
        stub("/1360000/VilageFcstInfoService_2.0/getVilageFcst", okJson(readFixture("kma/vilage-fcst.json")));
        stub("/1360000/MidFcstInfoService/getMidLandFcst", okJson(readFixture("kma/mid-land-fcst.json")));
        stub("/1360000/MidFcstInfoService/getMidTa", okJson(readFixture("kma/mid-ta.json")));
        stub(
                "/B090041/openapi/service/RiseSetInfoService/getLCRiseSetInfo",
                aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "text/xml;charset=UTF-8")
                        .withBody(readFixture("kasi/rise-set.xml")));
    }

    private void stub(String path, ResponseDefinitionBuilder response) {
        wireMock.stubFor(get(urlPathEqualTo(path)).willReturn(response));
    }

    private static String readFixture(String path) {
        try {
            return new ClassPathResource("fixtures/weather/" + path).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
