package com.moewadeul.trust.companion;

import java.util.List;

public record CompanionReviewWriteCommand(
        long revieweeId, boolean rejoinWanted, List<CompanionReviewTag> tags, String comment) {}
