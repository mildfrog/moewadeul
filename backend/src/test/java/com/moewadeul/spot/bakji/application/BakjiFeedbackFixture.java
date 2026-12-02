package com.moewadeul.spot.bakji.application;

public class BakjiFeedbackFixture {

    private final BakjiFeedbackService bakjiFeedbackService;

    BakjiFeedbackFixture(BakjiFeedbackService bakjiFeedbackService) {
        this.bakjiFeedbackService = bakjiFeedbackService;
    }

    public void reportProblem(long memberId, long spotId, String reason, String detail) {
        bakjiFeedbackService.reportProblem(memberId, spotId, new BakjiProblemReportCommand(reason, detail));
    }
}
