package com.moewadeul.publicdata.forest.domain;

public record ForestStandardRecord(
        String name,
        String province,
        String lodgingAvailable,
        String address,
        String phone,
        String homepage,
        String latitude,
        String longitude,
        String sourceDate) {}
