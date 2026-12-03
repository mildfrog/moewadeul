package com.moewadeul.spot.park.domain;

import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
public record BakjiRejudgeCounts(int judged, int newlyWarned, int cleared) {

    public BakjiRejudgeCounts plus(BakjiRejudgeCounts other) {
        return new BakjiRejudgeCounts(judged + other.judged, newlyWarned + other.newlyWarned, cleared + other.cleared);
    }
}
