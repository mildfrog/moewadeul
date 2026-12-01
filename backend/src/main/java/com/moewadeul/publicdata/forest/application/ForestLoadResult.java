package com.moewadeul.publicdata.forest.application;

import com.moewadeul.spot.publicspot.application.PublicSpotUpsertResult;
import java.time.LocalDate;

record ForestLoadResult(
        LocalDate sourceDate, int processedCount, int inserted, int updated, int unchanged, int removed, int skipped) {

    static ForestLoadResult of(
            LocalDate sourceDate, int processedCount, int parseSkipped, PublicSpotUpsertResult upserted, int removed) {
        return new ForestLoadResult(
                sourceDate,
                processedCount,
                upserted.inserted(),
                upserted.updated(),
                upserted.unchanged(),
                removed,
                parseSkipped + upserted.skipped());
    }
}
