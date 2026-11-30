package com.moewadeul.trust.companion;

import java.util.List;

record CompanionReviewWriteCommand(
        long revieweeId, boolean rejoinWanted, List<CompanionReviewTag> tags, String comment) {}
