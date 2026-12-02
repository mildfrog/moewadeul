package com.moewadeul.trust.companion.application;

import com.moewadeul.trust.companion.domain.CompanionReviewTag;
import java.util.List;

public record CompanionReviewWriteCommand(
        long revieweeId, boolean rejoinWanted, List<CompanionReviewTag> tags, String comment) {}
