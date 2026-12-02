package archfixture.layered.violation.r5.misplaced.spot.place.infrastructure;

import org.springframework.transaction.annotation.Transactional;

class SpotClient {

    @Transactional
    void call() {}
}
