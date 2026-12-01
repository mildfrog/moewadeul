package com.moewadeul.trust.profile.infrastructure;

import com.moewadeul.trust.companion.domain.CompanionReviewTag;

public record TagCountRow(CompanionReviewTag tag, long count) {}
