package com.moewadeul.content.report;

import com.moewadeul.common.moderation.ContentReportReason;

record MemoryReportCommand(ContentReportReason reason, String content) {}
