package archfixture.layered.violation.r8.caller.spot.place.application;

class SpotCleanupScheduler {

    private final SpotApplier applier;

    SpotCleanupScheduler(SpotApplier applier) {
        this.applier = applier;
    }

    void cleanUp() {
        applier.apply();
    }
}
