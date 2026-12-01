package com.moewadeul.weather.forecast.domain;

import java.util.Map;

public record KmaMidTermRecord(Map<String, String> fields) {

    public KmaMidTermRecord {
        fields = Map.copyOf(fields);
    }

    public String get(String field) {
        return fields.get(field);
    }
}
