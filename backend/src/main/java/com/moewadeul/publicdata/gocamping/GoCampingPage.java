package com.moewadeul.publicdata.gocamping;

import java.util.List;

public record GoCampingPage(int totalCount, int pageNo, int numOfRows, List<GoCampingRecord> items) {

    public GoCampingPage {
        items = List.copyOf(items);
    }
}
