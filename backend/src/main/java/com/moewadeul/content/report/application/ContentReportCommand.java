package com.moewadeul.content.report.application;

import com.moewadeul.moderation.review.domain.ContentReportReason;

public record ContentReportCommand(ContentReportReason reason, String content) {}
