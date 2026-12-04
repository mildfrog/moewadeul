package com.moewadeul.weather.forecast.domain;

import java.time.LocalDate;
import java.time.LocalTime;
import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
public record SunTimes(LocalDate date, LocalTime sunrise, LocalTime sunset, LocalTime civilTwilightEnd) {}
