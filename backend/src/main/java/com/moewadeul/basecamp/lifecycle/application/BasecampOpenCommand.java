package com.moewadeul.basecamp.lifecycle.application;

import com.moewadeul.basecamp.lifecycle.domain.JoinCondition;
import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.CommonErrorCode;
import com.moewadeul.common.profile.AgeGroup;
import com.moewadeul.common.profile.TrustLevel;
import com.moewadeul.trust.profile.domain.TrustDetail;
import java.time.LocalDate;

public record BasecampOpenCommand(
        long spotId,
        String title,
        String description,
        LocalDate startDate,
        LocalDate endDate,
        int capacity,
        JoinConditionCommand joinCondition) {

    public record JoinConditionCommand(
            Integer minTrustLevel, Integer ageGroupMin, Integer ageGroupMax, boolean sameGenderOnly) {

        JoinCondition toJoinCondition(TrustDetail trust) {
            try {
                JoinCondition condition = JoinCondition.none();
                if (minTrustLevel != null) {
                    condition = condition.withMinTrustLevel(
                            TrustLevel.find(minTrustLevel).orElse(null));
                }
                condition = withAgeGroupRange(condition);
                if (sameGenderOnly) {
                    condition = condition.withSameGenderOnly(trust.verifiedGender());
                }
                return condition;
            } catch (IllegalArgumentException e) {
                throw new BusinessException(CommonErrorCode.INVALID_INPUT, e.getMessage());
            }
        }

        private JoinCondition withAgeGroupRange(JoinCondition condition) {
            if (ageGroupMin == null && ageGroupMax == null) {
                return condition;
            }
            if (ageGroupMin == null || ageGroupMax == null) {
                throw new IllegalArgumentException("연령대 하한과 상한은 함께 보내야 합니다.");
            }
            return condition.withAgeGroupRange(AgeGroup.ofDecade(ageGroupMin), AgeGroup.ofDecade(ageGroupMax));
        }
    }
}
