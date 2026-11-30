package archfixture.c.violation.r8.caller.spot.place;

class SpotService {

    private final SpotApplier applier;

    SpotService(SpotApplier applier) {
        this.applier = applier;
    }

    void recalculate() {
        applier.apply();
    }
}
