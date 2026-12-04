package archfixture.layered.violation.transactional.misplaced.spot.place.infrastructure;

import org.springframework.transaction.annotation.Transactional;

class SpotClient {

    @Transactional
    void call() {}
}
