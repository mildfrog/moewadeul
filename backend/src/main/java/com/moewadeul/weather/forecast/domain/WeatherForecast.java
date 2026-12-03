package com.moewadeul.weather.forecast.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
public record WeatherForecast(String source, List<ShortTermForecast> shortTerm, List<MidTermForecast> midTerm) {

    public static final String KMA_SOURCE = "기상청";

    public WeatherForecast {
        shortTerm = List.copyOf(shortTerm);
        midTerm = List.copyOf(midTerm);
    }

    @NamedInterface(name = "api", propagate = false)
    public record ShortTermForecast(
            Instant at, Integer temperature, Integer precipitationProbability, Double windSpeed) {}

    @NamedInterface(name = "api", propagate = false)
    public record MidTermForecast(
            LocalDate date,
            Integer minTemperature,
            Integer maxTemperature,
            String amSky,
            String pmSky,
            Integer amPrecipitationProbability,
            Integer pmPrecipitationProbability) {}
}
