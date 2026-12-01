package archfixture.layered.compliant.spot.place.infrastructure;

public record SpotStatsRow(long cell, long count) {

    public record Range(long from, long to) {}
}
