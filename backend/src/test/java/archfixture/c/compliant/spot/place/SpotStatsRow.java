package archfixture.c.compliant.spot.place;

public record SpotStatsRow(long cell, long count) {

    public record Range(long from, long to) {}
}
