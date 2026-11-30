package archfixture.c.compliant.spot.place;

import jakarta.persistence.Entity;

@Entity
class Spot {

    private String name;

    String name() {
        return name;
    }
}
