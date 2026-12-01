package com.moewadeul.spot.bakji.domain;

import com.moewadeul.spot.park.domain.SpotParkWarning;
import java.util.List;

public record BakjiSubmission(
        long spotId,
        SpotParkWarning parkWarning,
        String guide,
        String notice,
        List<BakjiDuplicateCandidate> duplicateCandidates) {

    public BakjiSubmission {
        duplicateCandidates = List.copyOf(duplicateCandidates);
    }
}
