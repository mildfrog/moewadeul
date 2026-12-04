package archfixture.layered.violation.clock.now.spot.place.application;

import java.time.Instant;

class SpotService {

    Instant now() {
        return Instant.now();
    }
}
