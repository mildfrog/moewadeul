package com.moewadeul.trust.sanction.application;

public class SanctionExpiryFixture {

    private final SanctionExpiryService service;

    SanctionExpiryFixture(SanctionExpiryService service) {
        this.service = service;
    }

    public void run() {
        service.run();
    }
}
