package archfixture.layered.violation.r15.proxy.spot.place.infrastructure;

public record SpotSummaryRow(long id, String name) {

    record Badge(String label) {}
}
