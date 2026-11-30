package com.moewadeul.trust.sanction;

public class SanctionExpiryFixture {

    private final SanctionExpiryService service;

    SanctionExpiryFixture(SanctionExpiryService service) {
        this.service = service;
    }

    public void run() {
        service.run();
    }
}
