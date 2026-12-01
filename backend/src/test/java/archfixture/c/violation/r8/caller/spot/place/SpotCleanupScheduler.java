package archfixture.c.violation.r8.caller.spot.place;

class SpotCleanupScheduler {

    private final SpotApplier applier;

    SpotCleanupScheduler(SpotApplier applier) {
        this.applier = applier;
    }

    void cleanUp() {
        applier.apply();
    }
}
