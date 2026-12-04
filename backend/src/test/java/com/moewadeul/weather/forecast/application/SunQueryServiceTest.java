package com.moewadeul.weather.forecast.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.moewadeul.common.external.ExternalApiMetrics;
import com.moewadeul.weather.forecast.domain.KasiRiseSetRecord;
import com.moewadeul.weather.forecast.domain.SunTimes;
import com.moewadeul.weather.forecast.infrastructure.KasiClient;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.resilience.InvocationRejectedException;
import org.springframework.transaction.support.TransactionSynchronizationManager;

class SunQueryServiceTest {

    private final KasiClient kasiClient = mock(KasiClient.class);
    private final SunQueryService service = new SunQueryService(kasiClient, null, null, null);

    @AfterEach
    void clearTransaction() {
        TransactionSynchronizationManager.setActualTransactionActive(false);
    }

    @Test
    @DisplayName("[F-09][NFR-05] 진행 중인 천문연 호출을 기다릴 자리가 없으면 예외 없이 출몰시각 없이 응답하고, 자리가 없었던 수만 따로 지표에 남긴다")
    void returnsEmptyWithoutWaitingWhenNoWaiterSlotIsLeft() throws Exception {
        // given
        LocalDate date = LocalDate.of(2026, 10, 5);
        MeterRegistry meterRegistry = new SimpleMeterRegistry();
        SunQueryService busy = new SunQueryService(
                kasiClient,
                new WeatherCaches(meterRegistry),
                new ExternalApiMetrics(meterRegistry),
                new WeatherCacheMetrics(meterRegistry));
        CountDownLatch loading = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        when(kasiClient.getRiseSet(any(), anyDouble(), anyDouble())).thenAnswer(invocation -> {
            loading.countDown();
            release.await(5, TimeUnit.SECONDS);
            return Optional.<KasiRiseSetRecord>empty();
        });
        ExecutorService executor = Executors.newFixedThreadPool(WeatherCaches.MAX_WAITERS + 1);
        try {
            List<Future<Optional<SunTimes>>> inFlight = new ArrayList<>();
            inFlight.add(executor.submit(() -> busy.sunTimes(37.5, 127.0, date)));
            assertThat(loading.await(5, TimeUnit.SECONDS)).isTrue();
            List<Thread> waiters = new CopyOnWriteArrayList<>();
            for (int i = 0; i < WeatherCaches.MAX_WAITERS; i++) {
                inFlight.add(executor.submit(() -> {
                    waiters.add(Thread.currentThread());
                    return busy.sunTimes(37.5, 127.0, date);
                }));
            }
            await().atMost(Duration.ofSeconds(5))
                    .until(() -> waiters.size() == WeatherCaches.MAX_WAITERS
                            && waiters.stream().allMatch(thread -> thread.getState() == Thread.State.WAITING));

            // when
            Optional<SunTimes> rejected = busy.sunTimes(37.5, 127.0, date);

            // then
            assertThat(rejected).isEmpty();
            assertThat(inFlight).noneMatch(Future::isDone);
            assertThat(meterRegistry
                            .get("moewadeul.weather.cache.busy")
                            .tag("api", "kasi")
                            .counter()
                            .count())
                    .isEqualTo(1.0);
            assertThat(meterRegistry.find("moewadeul.external.api.rejected").counter())
                    .isNull();
            assertThat(meterRegistry.find("moewadeul.external.api.fallbacks").counter())
                    .isNull();
        } finally {
            release.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    @DisplayName("[F-09] 같은 0.1도 칸의 장소는 칸 가운데 좌표로 천문연을 한 번만 부르고 결과를 나눠 쓴다")
    void sharesOneCallPerTenthDegreeCell() {
        // given
        LocalDate date = LocalDate.of(2026, 10, 5);
        MeterRegistry meterRegistry = new SimpleMeterRegistry();
        SunQueryService cached = new SunQueryService(
                kasiClient,
                new WeatherCaches(meterRegistry),
                new ExternalApiMetrics(meterRegistry),
                new WeatherCacheMetrics(meterRegistry));
        when(kasiClient.getRiseSet(any(), anyDouble(), anyDouble()))
                .thenReturn(Optional.of(new KasiRiseSetRecord("20261005", "0631", "1809", "1836")));

        // when
        Optional<SunTimes> first = cached.sunTimes(37.5312, 126.9765, date);
        Optional<SunTimes> sameCell = cached.sunTimes(37.4688, 127.0449, date);
        cached.sunTimes(37.5712, 126.9765, date);

        // then
        assertThat(sameCell).isEqualTo(first).isPresent();
        verify(kasiClient).getRiseSet(eq(date), eq(37.5), eq(127.0));
        verify(kasiClient).getRiseSet(eq(date), eq(37.6), eq(127.0));
        verifyNoMoreInteractions(kasiClient);
    }

    @Test
    @DisplayName("[F-09][NFR-05] 천문연 동시 호출 한도에 닿아 거부되면 출몰시각 없이 응답하고, 거부한 수와 출몰시각 없이 응답한 수를 지표에 남긴다")
    void returnsEmptyWhenConcurrencyLimitRejects() {
        // given
        MeterRegistry meterRegistry = new SimpleMeterRegistry();
        SunQueryService limited = new SunQueryService(
                kasiClient,
                new WeatherCaches(meterRegistry),
                new ExternalApiMetrics(meterRegistry),
                new WeatherCacheMetrics(meterRegistry));
        when(kasiClient.getRiseSet(any(), anyDouble(), anyDouble()))
                .thenThrow(new InvocationRejectedException("Concurrency limit reached", kasiClient));

        // when
        Optional<SunTimes> sunTimes = limited.sunTimes(37.5, 127.0, LocalDate.of(2026, 10, 5));

        // then
        assertThat(sunTimes).isEmpty();
        assertThat(meterRegistry
                        .get("moewadeul.external.api.rejected")
                        .tag("api", "kasi")
                        .counter()
                        .count())
                .isEqualTo(1.0);
        assertThat(meterRegistry
                        .get("moewadeul.external.api.fallbacks")
                        .tag("api", "kasi")
                        .counter()
                        .count())
                .isEqualTo(1.0);
    }

    @Test
    @DisplayName("일출·일몰 시각을 트랜잭션 안에서 부르면 천문연에 묻기 전에 거부한다")
    void rejectsTransaction() {
        TransactionSynchronizationManager.setActualTransactionActive(true);

        assertThatThrownBy(() -> service.sunTimes(37.5, 127.0, LocalDate.of(2026, 10, 5)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageStartingWith("트랜잭션 밖에서 불러야 합니다.");
        verifyNoInteractions(kasiClient);
    }
}
