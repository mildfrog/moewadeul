package archfixture.layered.violation.r8.caller.spot.place.application;

class SpotService {

    private final SpotApplier applier;

    SpotService(SpotApplier applier) {
        this.applier = applier;
    }

    void recalculate() {
        applier.apply();
    }
}
