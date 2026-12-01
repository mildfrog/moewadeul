package com.moewadeul.trust.companion.application;

import java.util.List;

public class ReceivedReviewFixture {

    private final CompanionReviewQueryService service;

    ReceivedReviewFixture(CompanionReviewQueryService service) {
        this.service = service;
    }

    public List<?> received(long memberId, int page, int size) {
        return service.received(memberId, page, size).content();
    }
}
