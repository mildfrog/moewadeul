package com.moewadeul.basecamp.query.application;

import com.moewadeul.basecamp.lifecycle.domain.BasecampMemberRole;
import com.moewadeul.basecamp.lifecycle.domain.BasecampRelation;
import com.moewadeul.basecamp.lifecycle.domain.BasecampStatus;
import com.moewadeul.basecamp.query.domain.BasecampSpotType;
import com.moewadeul.basecamp.query.domain.JoinEligibility;
import com.moewadeul.common.profile.AgeGroup;
import com.moewadeul.common.profile.Gender;
import com.moewadeul.common.profile.TrustLevel;
import java.time.LocalDate;
import java.util.List;

public record BasecampDetailView(
        long basecampId,
        String title,
        String description,
        SpotSummary spot,
        LocalDate startDate,
        LocalDate endDate,
        int capacity,
        int headcount,
        BasecampStatus status,
        JoinConditionSummary joinCondition,
        DetailMember leader,
        List<DetailMember> members,
        BasecampRelation myRelation,
        String contactInfo,
        JoinEligibility eligibility) {

    public record SpotSummary(long spotId, String name, BasecampSpotType type, double lat, double lng) {}

    public record DetailMember(
            long memberId,
            String nickname,
            BasecampMemberRole role,
            AgeGroup ageGroup,
            boolean ageGroupVerified,
            Gender gender,
            boolean genderVerified,
            TrustLevel trustLevel,
            int completedCompanions) {}
}
