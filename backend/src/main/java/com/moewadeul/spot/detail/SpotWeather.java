package com.moewadeul.spot.detail;

import com.moewadeul.weather.forecast.SunTimes;
import com.moewadeul.weather.forecast.WeatherForecast;

public record SpotWeather(WeatherForecast forecast, SunTimes sun) {}
