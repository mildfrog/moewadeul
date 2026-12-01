package com.moewadeul.basecamp.membership.presentation;

import com.moewadeul.basecamp.lifecycle.domain.KickReason;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

record BasecampKickRequest(
        @Schema(description = "강퇴 사유.") @NotNull(message = "내보내는 이유를 골라 주세요.")
        KickReason reason) {}
