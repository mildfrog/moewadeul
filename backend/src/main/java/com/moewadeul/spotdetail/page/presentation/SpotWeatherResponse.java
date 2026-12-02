package com.moewadeul.spotdetail.page.presentation;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.moewadeul.spotdetail.page.domain.SpotWeather;
import com.moewadeul.weather.forecast.domain.SunTimes;
import com.moewadeul.weather.forecast.domain.WeatherForecast;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.jspecify.annotations.Nullable;

record SpotWeatherResponse(@Nullable Weather weather) {

    static SpotWeatherResponse from(SpotWeather weather) {
        return new SpotWeatherResponse(weather == null ? null : Weather.from(weather));
    }

    public record Weather(
            String source,
            List<ShortTerm> shortTerm,
            List<MidTerm> midTerm,
            @Nullable Sun sun) {

        static Weather from(SpotWeather weather) {
            WeatherForecast forecast = weather.forecast();
            return new Weather(
                    forecast.source(),
                    forecast.shortTerm().stream().map(ShortTerm::from).toList(),
                    forecast.midTerm().stream().map(MidTerm::from).toList(),
                    weather.sun() == null ? null : Sun.from(weather.sun()));
        }
    }

    public record ShortTerm(
            Instant at,
            @Nullable Integer temperature,
            @Nullable Integer precipitationProbability,
            @Nullable Double windSpeed) {

        static ShortTerm from(WeatherForecast.ShortTermForecast forecast) {
            return new ShortTerm(
                    forecast.at(), forecast.temperature(), forecast.precipitationProbability(), forecast.windSpeed());
        }
    }

    public record MidTerm(
            LocalDate date,
            @Nullable Integer minTemperature,
            @Nullable Integer maxTemperature,
            @Nullable String amSky,
            @Nullable String pmSky,
            @Nullable Integer amPrecipitationProbability,
            @Nullable Integer pmPrecipitationProbability) {

        static MidTerm from(WeatherForecast.MidTermForecast forecast) {
            return new MidTerm(
                    forecast.date(),
                    forecast.minTemperature(),
                    forecast.maxTemperature(),
                    forecast.amSky(),
                    forecast.pmSky(),
                    forecast.amPrecipitationProbability(),
                    forecast.pmPrecipitationProbability());
        }
    }

    public record Sun(
            LocalDate date,
            @JsonFormat(pattern = "HH:mm") LocalTime sunrise,
            @JsonFormat(pattern = "HH:mm") LocalTime sunset,
            @JsonFormat(pattern = "HH:mm") LocalTime civilTwilightEnd) {

        static Sun from(SunTimes sun) {
            return new Sun(sun.date(), sun.sunrise(), sun.sunset(), sun.civilTwilightEnd());
        }
    }
}
