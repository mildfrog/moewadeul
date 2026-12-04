package archfixture.layered.violation.clock.now.spot.place.domain;

class SpotStopwatch {

    long startedAt() {
        return System.currentTimeMillis();
    }
}
