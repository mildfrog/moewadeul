package archfixture.layered.violation.r5.misplaced.spot.place.domain;

import jakarta.persistence.Entity;
import org.springframework.transaction.annotation.Transactional;

@Entity
class Spot {

    @Transactional
    void rename() {}
}
