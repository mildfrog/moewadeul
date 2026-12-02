package archfixture.layered.violation.r16.cycle.spot.place.domain;

import archfixture.layered.violation.r16.cycle.spot.map.domain.MapPin;

public class Place {

    public MapPin pin() {
        return new MapPin(this);
    }
}
