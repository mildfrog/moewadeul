package com.moewadeul.spotdetail.page.domain;

import com.moewadeul.weather.forecast.domain.SunTimes;
import com.moewadeul.weather.forecast.domain.WeatherForecast;

public record SpotWeather(WeatherForecast forecast, SunTimes sun) {}
