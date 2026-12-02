package com.moewadeul.aisearch.interpret.domain;

import com.moewadeul.common.time.KoreaTime;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;

public final class AiSearchDay {

    private AiSearchDay() {}

    public static Duration untilNextDay(Instant now, LocalDate date) {
        return Duration.between(
                now, date.plusDays(1).atStartOfDay(KoreaTime.ZONE).toInstant());
    }
}
