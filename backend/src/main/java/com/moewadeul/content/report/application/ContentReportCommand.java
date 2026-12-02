package com.moewadeul.content.report.application;

import com.moewadeul.common.moderation.ContentReportReason;

public record ContentReportCommand(ContentReportReason reason, String content) {}
