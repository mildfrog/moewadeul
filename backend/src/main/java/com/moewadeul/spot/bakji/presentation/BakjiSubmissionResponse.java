package com.moewadeul.spot.bakji.presentation;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.moewadeul.spot.bakji.domain.BakjiSubmission;
import com.moewadeul.spot.park.presentation.ParkWarningResponse;
import java.util.List;

record BakjiSubmissionResponse(
        long spotId,
        ParkWarningResponse parkWarning,
        String guide,
        @JsonInclude(JsonInclude.Include.NON_NULL) String notice,
        List<DuplicateCandidateResponse> duplicateCandidates) {

    static BakjiSubmissionResponse from(BakjiSubmission submission) {
        return new BakjiSubmissionResponse(
                submission.spotId(),
                ParkWarningResponse.from(submission.parkWarning()),
                submission.guide(),
                submission.notice(),
                submission.duplicateCandidates().stream()
                        .map(DuplicateCandidateResponse::from)
                        .toList());
    }
}
