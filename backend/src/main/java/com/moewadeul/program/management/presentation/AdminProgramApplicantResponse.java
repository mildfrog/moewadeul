package com.moewadeul.program.management.presentation;

import com.moewadeul.program.query.application.ProgramApplicantItem;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

record AdminProgramApplicantResponse(
        long applicationId,
        MemberResponse member,
        String status,
        @Nullable Instant paymentDueAt,
        @Nullable Instant confirmedAt,
        @Nullable Instant canceledAt,
        @Nullable String cancelReason,
        @Nullable Instant reviewRequestedAt,
        Instant createdAt) {

    static AdminProgramApplicantResponse from(ProgramApplicantItem item) {
        return new AdminProgramApplicantResponse(
                item.applicationId(),
                new MemberResponse(item.member().memberId(), item.member().nickname()),
                item.status(),
                item.paymentDueAt(),
                item.confirmedAt(),
                item.canceledAt(),
                item.cancelReason(),
                item.reviewRequestedAt(),
                item.createdAt());
    }

    public record MemberResponse(long memberId, String nickname) {}
}
