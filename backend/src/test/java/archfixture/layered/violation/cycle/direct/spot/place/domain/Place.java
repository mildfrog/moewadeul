package archfixture.layered.violation.cycle.direct.spot.place.domain;

import archfixture.layered.violation.cycle.direct.spot.map.domain.MapPin;

public class Place {

    public MapPin pin() {
        return new MapPin(this);
    }
}
