package com.moewadeul.spot.bakji.application;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.EnumParser;
import com.moewadeul.common.error.UniqueViolations;
import com.moewadeul.moderation.review.application.ReportQueue;
import com.moewadeul.moderation.review.domain.ReportTargetKind;
import com.moewadeul.spot.bakji.domain.BakjiConfirmation;
import com.moewadeul.spot.bakji.domain.BakjiConfirmationRepository;
import com.moewadeul.spot.bakji.domain.BakjiReport;
import com.moewadeul.spot.bakji.domain.BakjiReportReason;
import com.moewadeul.spot.bakji.domain.BakjiReportRepository;
import com.moewadeul.spot.place.domain.Spot;
import com.moewadeul.spot.place.domain.SpotErrorCode;
import com.moewadeul.spot.place.domain.SpotRepository;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BakjiFeedbackService {

    private static final String CONFIRMATION_UNIQUE_CONSTRAINT = "PRIMARY";
    private static final String REPORT_UNIQUE_CONSTRAINT = "uk_bakji_report_spot_id_reporter_id";
    private static final String REASON_MESSAGE = "신고 사유는 " + EnumParser.names(BakjiReportReason.class) + " 중 하나여야 해요.";

    private final SpotRepository spotRepository;
    private final BakjiConfirmationRepository bakjiConfirmationRepository;
    private final BakjiReportRepository bakjiReportRepository;
    private final ReportQueue reportQueue;
    private final Clock clock;

    // 박지 행 잠금이 첫 쿼리라서 숨김과 줄을 서고, 앞서 커밋된 확인까지 센다.
    @Transactional
    public long confirm(long memberId, long spotId) {
        Spot spot = spotRepository
                .findByIdForUpdate(spotId)
                .filter(Spot::isActiveBakji)
                .orElseThrow(BusinessException::notFound);
        if (bakjiConfirmationRepository.existsBySpotIdAndMemberId(spot.getId(), memberId)) {
            throw alreadyConfirmed();
        }
        saveConfirmation(BakjiConfirmation.of(spot.getId(), memberId, clock.instant()));
        return bakjiConfirmationRepository.countBySpotId(spot.getId());
    }

    @Transactional
    public void reportProblem(long memberId, long spotId, BakjiProblemReportCommand command) {
        BakjiReportReason reason = EnumParser.parse(BakjiReportReason.class, command.reason(), REASON_MESSAGE);
        reportQueue.enter(ReportTargetKind.BAKJI, spotId);
        Spot spot =
                spotRepository.findById(spotId).filter(Spot::isActiveBakji).orElseThrow(BusinessException::notFound);
        if (bakjiReportRepository.existsBySpotIdAndReporterId(spot.getId(), memberId)) {
            throw alreadyReported();
        }
        Instant now = clock.instant();
        saveReport(BakjiReport.of(spot.getId(), memberId, reason, command.content(), now));
        long unreviewedReportCount = bakjiReportRepository.countBySpotIdAndReviewedAtIsNull(spot.getId());
        if (reportQueue.lockIfReachesPendingReview(spot, unreviewedReportCount)) {
            spot.receiveReport(unreviewedReportCount, now);
        }
    }

    private void saveConfirmation(BakjiConfirmation confirmation) {
        try {
            bakjiConfirmationRepository.saveAndFlush(confirmation);
        } catch (DataIntegrityViolationException e) {
            throw UniqueViolations.translate(e, CONFIRMATION_UNIQUE_CONSTRAINT, SpotErrorCode.BAKJI_ALREADY_CONFIRMED);
        }
    }

    private void saveReport(BakjiReport report) {
        try {
            bakjiReportRepository.saveAndFlush(report);
        } catch (DataIntegrityViolationException e) {
            throw UniqueViolations.translate(e, REPORT_UNIQUE_CONSTRAINT, SpotErrorCode.BAKJI_ALREADY_REPORTED);
        }
    }

    private static BusinessException alreadyConfirmed() {
        return new BusinessException(SpotErrorCode.BAKJI_ALREADY_CONFIRMED);
    }

    private static BusinessException alreadyReported() {
        return new BusinessException(SpotErrorCode.BAKJI_ALREADY_REPORTED);
    }
}
