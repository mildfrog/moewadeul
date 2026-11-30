package com.moewadeul.publicdata.forest;

import java.util.List;

public record ForestStandardFile(List<ForestStandardRecord> records) {

    public ForestStandardFile {
        records = List.copyOf(records);
    }
}
