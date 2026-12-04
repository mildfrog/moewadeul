package com.moewadeul.weather.forecast.application;

import com.moewadeul.common.external.ExternalApiMetrics;
import com.moewadeul.common.time.KoreaTime;
import com.moewadeul.common.transaction.OutsideTransaction;
import com.moewadeul.weather.forecast.domain.KmaApiException;
import com.moewadeul.weather.forecast.domain.KmaBaseTimes;
import com.moewadeul.weather.forecast.domain.KmaForecastConverter;
import com.moewadeul.weather.forecast.domain.KmaMidTermRecord;
import com.moewadeul.weather.forecast.domain.MidTermRegion;
import com.moewadeul.weather.forecast.domain.MidTermRegions;
import com.moewadeul.weather.forecast.domain.WeatherCacheBusyException;
import com.moewadeul.weather.forecast.domain.WeatherForecast;
import com.moewadeul.weather.forecast.domain.WeatherForecast.MidTermForecast;
import com.moewadeul.weather.forecast.domain.WeatherForecast.ShortTermForecast;
import com.moewadeul.weather.forecast.infrastructure.KmaClient;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.modulith.NamedInterface;
import org.springframework.resilience.InvocationRejectedException;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
@NamedInterface(name = "api", propagate = false)
public class WeatherQueryService {

    private static final String API = "kma";

    private static final String MID_LAND_FCST = "getMidLandFcst";
    private static final String MID_TA = "getMidTa";

    private final KmaClient kmaClient;
    private final WeatherCaches caches;
    private final MidTermRegions midTermRegions;
    private final ExternalApiMetrics metrics;
    private final WeatherCacheMetrics cacheMetrics;
    private final Clock clock;

    public Optional<WeatherForecast> forecast(int nx, int ny, double lat, double lng) {
        OutsideTransaction.require("기상청 응답을 기다리는 동안 DB 커넥션을 쥐면 안 된다.");
        try {
            return Optional.of(fetchForecast(nx, ny, lat, lng));
        } catch (InvocationRejectedException | KmaApiException e) {
            return fallback(e);
        } catch (WeatherCacheBusyException e) {
            log.warn("기상청 응답을 기다리는 자리가 없어 날씨 없이 응답한다. reason={}", e.getMessage());
            cacheMetrics.recordCacheBusy(API);
            return Optional.empty();
        }
    }

    private Optional<WeatherForecast> fallback(RuntimeException e) {
        log.warn("기상청 날씨를 받지 못해 날씨 없이 응답한다. reason={}", e.getMessage());
        metrics.recordFallback(API);
        return Optional.empty();
    }

    private WeatherForecast fetchForecast(int nx, int ny, double lat, double lng) {
        Instant now = clock.instant();
        LocalDateTime base = KmaBaseTimes.shortTermBase(now);
        List<ShortTermForecast> published = caches.shortTerm(
                base,
                nx,
                ny,
                () -> KmaForecastConverter.toShortTerm(countingRejection(() -> kmaClient.getVilageFcst(base, nx, ny))));
        List<ShortTermForecast> shortTerm = KmaForecastConverter.upcoming(published, now);

        MidTermRegion region = midTermRegions.nearest(lat, lng);
        LocalDateTime tmFc = KmaBaseTimes.midTermBase(now);
        Optional<KmaMidTermRecord> land = caches.midTerm(
                MID_LAND_FCST,
                region.landRegId(),
                tmFc,
                () -> countingRejection(() -> kmaClient.getMidLandFcst(region.landRegId(), tmFc)));
        Optional<KmaMidTermRecord> ta = caches.midTerm(
                MID_TA,
                region.taRegId(),
                tmFc,
                () -> countingRejection(() -> kmaClient.getMidTa(region.taRegId(), tmFc)));
        List<MidTermForecast> midTerm =
                KmaForecastConverter.toMidTerm(land, ta, tmFc.toLocalDate(), KoreaTime.dateOf(now));

        return new WeatherForecast(WeatherForecast.KMA_SOURCE, shortTerm, midTerm);
    }

    // 캐시를 기다리던 요청들도 같은 거부를 받으므로, 거부는 기상청을 부른 로더에서 한 번만 센다.
    private <T> T countingRejection(Supplier<T> call) {
        try {
            return call.get();
        } catch (InvocationRejectedException e) {
            metrics.recordRejected(API);
            throw e;
        }
    }
}
