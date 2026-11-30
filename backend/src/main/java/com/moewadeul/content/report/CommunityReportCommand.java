package com.moewadeul.content.report;

import com.moewadeul.common.moderation.ContentReportReason;

record CommunityReportCommand(ContentReportReason reason, String content) {}
