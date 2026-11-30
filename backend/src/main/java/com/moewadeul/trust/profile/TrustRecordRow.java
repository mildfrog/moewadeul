package com.moewadeul.trust.profile;

record TrustRecordRow(
        long completedCompanions,
        long receivedReviews,
        long rejoinWanted,
        long recentEarlyLeaves,
        boolean recentSanction) {}
