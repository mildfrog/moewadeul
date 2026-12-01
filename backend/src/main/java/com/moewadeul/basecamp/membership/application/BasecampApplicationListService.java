package com.moewadeul.basecamp.membership.application;

import com.moewadeul.basecamp.lifecycle.domain.Basecamp;
import com.moewadeul.basecamp.lifecycle.domain.BasecampRepository;
import com.moewadeul.basecamp.membership.infrastructure.BasecampApplicationMapper;
import com.moewadeul.basecamp.membership.infrastructure.BasecampApplicationRow;
import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.CommonErrorCode;
import com.moewadeul.common.paging.PageSlice;
import com.moewadeul.trust.profile.application.MemberProfileQueryService;
import com.moewadeul.trust.profile.domain.MemberTrustProfile;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BasecampApplicationListService {

    private final BasecampRepository basecampRepository;
    private final BasecampApplicationMapper basecampApplicationMapper;
    private final MemberProfileQueryService memberProfileQueryService;

    @Transactional(readOnly = true)
    public PageSlice<BasecampApplicationItem> list(long basecampId, long leaderId, BasecampApplicationListQuery query) {
        Basecamp basecamp = basecampRepository.findById(basecampId).orElseThrow(BusinessException::notFound);
        if (!basecamp.isLeader(leaderId)) {
            throw new BusinessException(CommonErrorCode.ACCESS_DENIED);
        }
        List<BasecampApplicationRow> rows = basecampApplicationMapper.selectByStatus(
                basecampId,
                query.status(),
                PageSlice.offsetOf(query.page(), query.size()),
                PageSlice.fetchSize(query.size()));
        return PageSlice.of(rows, query.page(), query.size()).map(this::toItem);
    }

    private BasecampApplicationItem toItem(BasecampApplicationRow row) {
        MemberTrustProfile profile = memberProfileQueryService.findIncludingWithdrawn(row.applicantId());
        return new BasecampApplicationItem(
                row.applicationId(),
                row.status(),
                row.message(),
                row.appliedAt(),
                new BasecampApplicationItem.Applicant(
                        profile.memberId(),
                        profile.nickname(),
                        profile.ageGroup(),
                        profile.ageGroupVerified(),
                        profile.gender(),
                        profile.genderVerified(),
                        profile.trustLevel(),
                        profile.completedCompanions()));
    }
}
