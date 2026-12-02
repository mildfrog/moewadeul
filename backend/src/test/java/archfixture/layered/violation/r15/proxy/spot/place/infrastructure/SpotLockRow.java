package archfixture.layered.violation.r15.proxy.spot.place.infrastructure;

record SpotLockRow(long id) {

    static class Locked extends Exception {}
}
