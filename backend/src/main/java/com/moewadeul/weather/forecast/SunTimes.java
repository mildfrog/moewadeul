package com.moewadeul.weather.forecast;

import java.time.LocalDate;
import java.time.LocalTime;

public record SunTimes(LocalDate date, LocalTime sunrise, LocalTime sunset, LocalTime civilTwilightEnd) {}
