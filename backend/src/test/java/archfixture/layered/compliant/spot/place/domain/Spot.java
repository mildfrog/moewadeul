package archfixture.layered.compliant.spot.place.domain;

import jakarta.persistence.Entity;

@Entity
public class Spot {

    private String name;

    public String name() {
        return name;
    }
}
