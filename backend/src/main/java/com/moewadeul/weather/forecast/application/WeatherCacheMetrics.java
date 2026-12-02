package com.moewadeul.weather.forecast.application;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class WeatherCacheMetrics {

    private static final String CACHE_BUSY_COUNTER_NAME = "moewadeul.weather.cache.busy";

    private final MeterRegistry meterRegistry;

    void recordCacheBusy(String api) {
        Counter.builder(CACHE_BUSY_COUNTER_NAME)
                .description("같은 값을 받는 중인 호출을 기다릴 자리가 없어 날씨 없이 응답한 수")
                .tag("api", api)
                .register(meterRegistry)
                .increment();
    }
}
