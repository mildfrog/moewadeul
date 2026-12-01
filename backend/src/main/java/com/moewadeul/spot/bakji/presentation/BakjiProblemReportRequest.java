package com.moewadeul.spot.bakji.presentation;

import com.moewadeul.spot.bakji.application.BakjiProblemReportCommand;
import com.moewadeul.spot.bakji.domain.BakjiReport;
import com.moewadeul.spot.bakji.domain.BakjiReportReason;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record BakjiProblemReportRequest(
        @Schema(implementation = BakjiReportReason.class, description = "신고 사유.") @NotNull(message = "신고 사유를 골라 주세요.")
        String reason,

        @Size(max = BakjiReport.CONTENT_MAX_LENGTH, message = "신고 내용은 1000자 이하여야 해요.")
        String content) {

    BakjiProblemReportCommand toCommand() {
        return new BakjiProblemReportCommand(reason, content);
    }
}
