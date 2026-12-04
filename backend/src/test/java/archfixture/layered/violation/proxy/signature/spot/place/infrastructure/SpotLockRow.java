package archfixture.layered.violation.proxy.signature.spot.place.infrastructure;

record SpotLockRow(long id) {

    static class Locked extends Exception {}
}
