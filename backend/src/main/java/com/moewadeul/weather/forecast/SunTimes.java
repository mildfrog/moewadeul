package com.moewadeul.weather.forecast;

import com.moewadeul.common.module.ModuleApi;
import java.time.LocalDate;
import java.time.LocalTime;

@ModuleApi
public record SunTimes(LocalDate date, LocalTime sunrise, LocalTime sunset, LocalTime civilTwilightEnd) {}
