package com.moewadeul.trust.profile.infrastructure;

public record TrustRecordRow(
        long completedCompanions,
        long receivedReviews,
        long rejoinWanted,
        long recentEarlyLeaves,
        boolean recentSanction) {}
