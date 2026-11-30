package com.moewadeul.basecamp.query;

import java.util.List;

public record JoinEligibility(boolean canApply, List<JoinUnmetReason> unmetReasons) {

    public static JoinEligibility of(List<JoinUnmetReason> unmetReasons) {
        return new JoinEligibility(unmetReasons.isEmpty(), unmetReasons);
    }
}
