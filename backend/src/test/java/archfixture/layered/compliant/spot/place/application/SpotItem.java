package archfixture.layered.compliant.spot.place.application;

import archfixture.layered.compliant.spot.place.infrastructure.SpotRow;

record SpotItem(long id, String name) {

    static SpotItem from(SpotRow row) {
        return new SpotItem(row.id(), row.name());
    }
}
