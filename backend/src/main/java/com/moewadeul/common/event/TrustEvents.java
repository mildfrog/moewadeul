package com.moewadeul.common.event;

import java.time.Instant;

public final class TrustEvents {

    public static final String MEMBER_AGGREGATE_TYPE = "MEMBER";
    public static final String REPORT_AGGREGATE_TYPE = "MEMBER_REPORT";

    public static final String REPORT_RESOLVED = "MEMBER_REPORT_RESOLVED";
    public static final String SANCTION_CONFIRMED = "SANCTION_CONFIRMED";
    public static final String SUSPENSION_CONFIRMED = "SUSPENSION_CONFIRMED";
    public static final String MEMBER_WITHDRAWN = "MEMBER_WITHDRAWN";

    private TrustEvents() {}

    public record ReportResolvedPayload(long reportId, long reporterId, String result) {}

    public record SanctionConfirmedPayload(long memberId, long sanctionId, String sanctionType, Instant endsAt) {}

    public record SanctionPayload(long memberId, long sanctionId) {}

    public record WithdrawalPayload(long memberId) {}
}
