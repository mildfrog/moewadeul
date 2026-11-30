package archfixture.c.compliant.spot.place;

record SpotItem(long id, String name) {

    static SpotItem from(SpotRow row) {
        return new SpotItem(row.id(), row.name());
    }
}
