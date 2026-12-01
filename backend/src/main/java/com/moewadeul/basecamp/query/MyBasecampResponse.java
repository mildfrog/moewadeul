package com.moewadeul.basecamp.query;

import com.moewadeul.basecamp.lifecycle.BasecampRelation;
import com.moewadeul.basecamp.lifecycle.BasecampStatus;
import java.time.LocalDate;

record MyBasecampResponse(
        long basecampId,
        String title,
        SpotEntry spot,
        LocalDate startDate,
        LocalDate endDate,
        int capacity,
        int headcount,
        BasecampStatus status,
        BasecampRelation myRelation) {

    static MyBasecampResponse from(MyBasecampItem item) {
        return new MyBasecampResponse(
                item.basecampId(),
                item.title(),
                new SpotEntry(
                        item.spot().spotId(), item.spot().name(), item.spot().type()),
                item.startDate(),
                item.endDate(),
                item.capacity(),
                item.headcount(),
                item.status(),
                item.myRelation());
    }

    public record SpotEntry(long spotId, String name, BasecampSpotType type) {}
}
