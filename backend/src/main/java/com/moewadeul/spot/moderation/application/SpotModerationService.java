package com.moewadeul.spot.moderation.application;

import com.moewadeul.admin.audit.domain.AdminAuditAction;
import com.moewadeul.admin.audit.domain.AdminAuditTargetType;
import com.moewadeul.common.error.BusinessException;
import com.moewadeul.moderation.review.application.AdminModeration;
import com.moewadeul.moderation.review.application.ModerationResult;
import com.moewadeul.moderation.review.domain.ModerationTarget;
import com.moewadeul.spot.bakji.domain.BakjiReportRepository;
import com.moewadeul.spot.moderation.domain.SpotAuditDetail;
import com.moewadeul.spot.place.domain.Spot;
import com.moewadeul.spot.place.domain.SpotRepository;
import com.moewadeul.spot.publicspot.infrastructure.PublicSpotRemovalMapper;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SpotModerationService {

    private final SpotRepository spotRepository;
    private final BakjiReportRepository bakjiReportRepository;
    private final PublicSpotRemovalMapper publicSpotRemovalMapper;
    private final AdminModeration adminModeration;

    private final ModerationTarget<Spot> target = new ModerationTarget<>() {

        @Override
        public AdminAuditAction hideAction() {
            return AdminAuditAction.SPOT_HIDE;
        }

        @Override
        public AdminAuditAction restoreAction() {
            return AdminAuditAction.SPOT_RESTORE;
        }

        @Override
        public AdminAuditTargetType auditTargetType() {
            return AdminAuditTargetType.SPOT;
        }

        @Override
        public Spot lock(long spotId) {
            return spotRepository
                    .findByIdForUpdate(spotId)
                    .filter(spot -> !spot.isDeleted())
                    .orElseThrow(BusinessException::notFound);
        }

        @Override
        public int markReviewed(long spotId, Instant now) {
            return bakjiReportRepository.markReviewed(spotId, now);
        }

        @Override
        public void afterHide(Spot spot, Instant now) {
            if (spot.isPublicData()) {
                publicSpotRemovalMapper.clearSourceRemoved(List.of(spot.getId()), now);
            }
        }

        @Override
        public void afterRestore(Spot spot, Instant now) {
            if (spot.isPublicData()) {
                publicSpotRemovalMapper.markSourceRemovedIfAbsent(List.of(spot.getId()), now);
            }
        }

        @Override
        public Object auditDetail(Spot spot, Object transition) {
            return new SpotAuditDetail(spot.getType().name(), transition);
        }
    };

    @Transactional
    public ModerationResult hide(long spotId, long adminId) {
        return adminModeration.hide(target, spotId, adminId);
    }

    @Transactional
    public ModerationResult restore(long spotId, long adminId) {
        return adminModeration.restore(target, spotId, adminId);
    }
}
