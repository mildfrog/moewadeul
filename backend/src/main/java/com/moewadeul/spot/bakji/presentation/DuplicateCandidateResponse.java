package com.moewadeul.spot.bakji.presentation;

import com.moewadeul.spot.bakji.domain.BakjiDuplicateCandidate;

record DuplicateCandidateResponse(long spotId, String name, int distanceM) {

    static DuplicateCandidateResponse from(BakjiDuplicateCandidate candidate) {
        return new DuplicateCandidateResponse(candidate.spotId(), candidate.name(), candidate.distanceM());
    }
}
