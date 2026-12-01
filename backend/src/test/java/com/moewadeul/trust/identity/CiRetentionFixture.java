package com.moewadeul.trust.identity;

public class CiRetentionFixture {

    private final CiRetentionCleanupService service;

    CiRetentionFixture(CiRetentionCleanupService service) {
        this.service = service;
    }

    public int deleteRetentionExpired() {
        return service.deleteRetentionExpired();
    }
}
