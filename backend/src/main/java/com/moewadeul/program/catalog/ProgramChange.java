package com.moewadeul.program.catalog;

import java.util.List;

record ProgramChange(List<String> changedFields, int capacityBefore, int capacityAfter) {

    public boolean isCapacityChanged() {
        return capacityBefore != capacityAfter;
    }
}
