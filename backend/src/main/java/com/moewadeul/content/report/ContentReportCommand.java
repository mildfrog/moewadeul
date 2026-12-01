package com.moewadeul.content.report;

import com.moewadeul.common.moderation.ContentReportReason;

record ContentReportCommand(ContentReportReason reason, String content) {}
