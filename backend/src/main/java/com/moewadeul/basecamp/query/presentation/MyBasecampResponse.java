package com.moewadeul.basecamp.query.presentation;

import com.moewadeul.basecamp.lifecycle.domain.BasecampRelation;
import com.moewadeul.basecamp.lifecycle.domain.BasecampStatus;
import com.moewadeul.basecamp.query.application.MyBasecampItem;
import com.moewadeul.basecamp.query.domain.BasecampSpotType;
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
