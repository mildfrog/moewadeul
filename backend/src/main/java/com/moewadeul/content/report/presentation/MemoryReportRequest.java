package com.moewadeul.content.report.presentation;

import com.moewadeul.content.report.application.ContentReportCommand;
import com.moewadeul.content.report.domain.MemoryReport;
import com.moewadeul.moderation.review.domain.ContentReportReason;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record MemoryReportRequest(
        @Schema(description = "신고 사유.") @NotNull(message = "신고 사유를 골라 주세요.")
        ContentReportReason reason,

        @Size(max = MemoryReport.CONTENT_MAX_LENGTH, message = "신고 내용은 1000자 이하여야 해요.")
        String content) {

    ContentReportCommand toCommand() {
        return new ContentReportCommand(reason, content);
    }
}
