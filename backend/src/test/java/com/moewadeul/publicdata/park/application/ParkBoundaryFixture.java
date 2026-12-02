package com.moewadeul.publicdata.park.application;

import java.nio.file.Path;

public class ParkBoundaryFixture {

    private final ParkBoundaryLoadService parkBoundaryLoadService;

    ParkBoundaryFixture(ParkBoundaryLoadService parkBoundaryLoadService) {
        this.parkBoundaryLoadService = parkBoundaryLoadService;
    }

    public void load(Path file) {
        parkBoundaryLoadService.load(file).orElseThrow();
    }
}
