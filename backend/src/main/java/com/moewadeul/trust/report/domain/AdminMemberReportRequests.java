package com.moewadeul.trust.report.domain;

import com.moewadeul.trust.sanction.domain.SanctionType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

public final class AdminMemberReportRequests {

    private AdminMemberReportRequests() {}

    public record ActionRequest(
            @Valid @Nullable SanctionRequest sanction,
            Boolean hideReview,
            @Size(max = 1000) String note) {

        public boolean shouldHideReview() {
            return Boolean.TRUE.equals(hideReview);
        }
    }

    public record SanctionRequest(
            @NotNull SanctionType type,
            @NotBlank @Size(max = 500) String reason) {}

    public record DismissRequest(@Size(max = 1000) String note) {}
}
