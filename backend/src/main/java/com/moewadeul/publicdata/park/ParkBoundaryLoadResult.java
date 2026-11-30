package com.moewadeul.publicdata.park;

import com.moewadeul.spot.park.ProtectedAreaUpsertResult;
import java.time.LocalDate;

record ParkBoundaryLoadResult(LocalDate sourceDate, int processedCount, int inserted, int updated) {

    static ParkBoundaryLoadResult of(LocalDate sourceDate, int processedCount, ProtectedAreaUpsertResult upserted) {
        return new ParkBoundaryLoadResult(sourceDate, processedCount, upserted.inserted(), upserted.updated());
    }
}
