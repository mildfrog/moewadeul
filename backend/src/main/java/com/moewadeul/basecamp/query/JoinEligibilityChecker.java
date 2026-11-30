package com.moewadeul.basecamp.query;

import com.moewadeul.basecamp.lifecycle.Basecamp;
import com.moewadeul.basecamp.lifecycle.BasecampErrorCode;
import com.moewadeul.basecamp.lifecycle.BasecampSchedule;
import com.moewadeul.basecamp.lifecycle.BasecampScheduleMapper;
import com.moewadeul.basecamp.query.JoinEligibilityPolicy.Applicant;
import com.moewadeul.common.error.BusinessException;
import com.moewadeul.trust.application.profile.TrustSummaryService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JoinEligibilityChecker {

    private final TrustSummaryService trustSummaryService;
    private final BasecampSearchMapper basecampSearchMapper;
    private final BasecampScheduleMapper basecampScheduleMapper;

    public Applicant applicantOf(long memberId) {
        return JoinApplicants.from(trustSummaryService.detail(memberId));
    }

    public void requireEligible(Basecamp basecamp, Applicant applicant, long memberId) {
        boolean dateConflict = hasDateConflict(basecamp, memberId);
        List<JoinUnmetReason> reasons = JoinEligibilityPolicy.unmetReasons(
                basecamp.getJoinCondition(), applicant, dateConflict, PriorRelation.NONE);
        if (!reasons.isEmpty()) {
            throw toException(reasons.get(0));
        }
    }

    public JoinEligibility judge(Basecamp basecamp, long viewerId) {
        Applicant applicant = applicantOf(viewerId);
        PriorRelation prior = basecampSearchMapper.selectViewerHistory(viewerId, List.of(basecamp.getId())).stream()
                .findFirst()
                .map(history -> PriorRelation.of(history.memberStatus(), history.applicationStatus()))
                .orElse(PriorRelation.NONE);
        return JoinEligibility.of(JoinEligibilityPolicy.unmetReasons(
                basecamp.getJoinCondition(), applicant, hasDateConflict(basecamp, viewerId), prior));
    }

    private boolean hasDateConflict(Basecamp basecamp, long memberId) {
        BasecampSchedule target =
                new BasecampSchedule(basecamp.getId(), basecamp.getStartDate(), basecamp.getEndDate());
        return JoinEligibilityPolicy.hasDateConflict(
                target, basecampScheduleMapper.selectInProgressSchedules(memberId));
    }

    private static BusinessException toException(JoinUnmetReason reason) {
        return switch (reason) {
            case TRUST_LEVEL, AGE_GROUP, GENDER -> new BusinessException(BasecampErrorCode.BASECAMP_CONDITION_NOT_MET);
            case DATE_CONFLICT -> new BusinessException(BasecampErrorCode.BASECAMP_DATE_CONFLICT);
            case ALREADY_JOINED -> new BusinessException(BasecampErrorCode.BASECAMP_ALREADY_APPLIED);
            case REAPPLY_NOT_ALLOWED -> new BusinessException(BasecampErrorCode.BASECAMP_REAPPLY_NOT_ALLOWED);
        };
    }
}
