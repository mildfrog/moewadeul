package com.moewadeul.basecamp.membership.presentation;

import com.moewadeul.basecamp.lifecycle.domain.BasecampApplication;
import com.moewadeul.basecamp.membership.application.BasecampApplyCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

record BasecampApplyRequest(
        @Schema(description = "캠프 리더에게 전하는 말. 생략할 수 있다.")
        @Size(max = BasecampApplication.MESSAGE_MAX_LENGTH, message = "신청 메시지는 500자 이하여야 해요.")
        String message) {

    BasecampApplyCommand toCommand(long basecampId, long memberId) {
        return new BasecampApplyCommand(basecampId, memberId, message);
    }

    static BasecampApplyRequest empty() {
        return new BasecampApplyRequest(null);
    }
}
