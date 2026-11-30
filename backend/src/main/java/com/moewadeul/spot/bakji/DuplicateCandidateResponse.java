package com.moewadeul.spot.bakji;

record DuplicateCandidateResponse(long spotId, String name, int distanceM) {

    static DuplicateCandidateResponse from(BakjiDuplicateCandidate candidate) {
        return new DuplicateCandidateResponse(candidate.spotId(), candidate.name(), candidate.distanceM());
    }
}
