package com.moewadeul.trust.sanction;

public class SanctionLiftFixture {

    public static final String REVOKE = SanctionLiftReason.REVOKE.name();
    public static final String END_EARLY = SanctionLiftReason.END_EARLY.name();

    private final SanctionLiftService service;

    SanctionLiftFixture(SanctionLiftService service) {
        this.service = service;
    }

    public String lift(long sanctionId, String reason, long adminId) {
        return service.lift(sanctionId, SanctionLiftReason.valueOf(reason), adminId)
                .status();
    }
}
