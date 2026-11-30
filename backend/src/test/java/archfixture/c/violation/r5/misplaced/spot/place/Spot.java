package archfixture.c.violation.r5.misplaced.spot.place;

import jakarta.persistence.Entity;
import org.springframework.transaction.annotation.Transactional;

@Entity
class Spot {

    @Transactional
    void rename() {}
}
