package com.moewadeul.publicdata.park.domain;

import java.time.LocalDate;
import java.util.List;

public record ParkBoundaryFile(LocalDate sourceDate, List<ParkBoundaryRecord> records) {

    public ParkBoundaryFile {
        records = List.copyOf(records);
    }
}
