package com.moewadeul.trust.profile.infrastructure;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.moewadeul.trust.companion.domain.CompanionReviewTag;
import com.moewadeul.trust.identity.domain.IdentityVerificationRepository;
import com.moewadeul.trust.profile.application.TrustSummaryService;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.stream.Collectors;

public class TrustRecordFixture {

    private final TrustRecordMapper mapper;

    TrustRecordFixture(TrustRecordMapper mapper) {
        this.mapper = mapper;
    }

    public CompanionRecordCounts companionRecord(long memberId, Instant revealCutoff, Instant recentSince) {
        TrustRecordRow row = mapper.selectCompanionRecord(memberId, revealCutoff, recentSince);
        return new CompanionRecordCounts(
                row.completedCompanions(),
                row.receivedReviews(),
                row.rejoinWanted(),
                row.recentEarlyLeaves(),
                row.recentSanction());
    }

    public Map<CompanionReviewTag, Long> revealedTagCounts(long memberId, Instant revealCutoff) {
        return mapper.selectRevealedTagCounts(memberId, revealCutoff).stream()
                .collect(Collectors.toMap(TagCountRow::tag, TagCountRow::count));
    }

    public static TrustSummaryService summaryWithoutCompanionRecord(
            IdentityVerificationRepository repository, Clock clock) {
        TrustRecordMapper mapper = mock(TrustRecordMapper.class);
        when(mapper.selectCompanionRecord(anyLong(), any(), any())).thenReturn(new TrustRecordRow(0, 0, 0, 0, false));
        return new TrustSummaryService(repository, mapper, clock);
    }

    public record CompanionRecordCounts(
            long completedCompanions,
            long receivedReviews,
            long rejoinWanted,
            long recentEarlyLeaves,
            boolean recentSanction) {}
}
