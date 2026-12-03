package com.moewadeul.content.review.application;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.CommonErrorCode;
import com.moewadeul.common.error.UniqueViolations;
import com.moewadeul.common.image.ImageView;
import com.moewadeul.common.transaction.OutsideTransaction;
import com.moewadeul.content.review.domain.ReviewErrorCode;
import com.moewadeul.content.review.domain.SpotReview;
import com.moewadeul.content.review.domain.SpotReviewRepository;
import com.moewadeul.content.review.infrastructure.SpotReviewMapper;
import com.moewadeul.spot.place.application.ActiveSpotChecker;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class SpotReviewCommandService {

    private static final String UNIQUE_CONSTRAINT = "uk_spot_review_spot_member_visited_date";

    private final ActiveSpotChecker activeSpotChecker;
    private final SpotReviewRepository spotReviewRepository;
    private final SpotReviewMapper spotReviewMapper;
    private final ReviewImageAttachments reviewImageAttachments;
    private final ReviewImageReader reviewImageReader;
    private final TransactionTemplate transaction;
    private final Clock clock;

    public long write(long memberId, long spotId, SpotReviewWriteCommand command) {
        OutsideTransaction.require("이미지 사전 검사는 저장소를 부르므로 작성 트랜잭션보다 먼저 끝나야 한다.");
        reviewImageAttachments.precheck(memberId, null, command.imageIds());
        return transaction.execute(status -> writeLocked(memberId, spotId, command));
    }

    public SpotReviewItem revise(long memberId, long reviewId, SpotReviewReviseCommand command) {
        OutsideTransaction.require("이미지 사전 검사는 저장소를 부르므로 수정 트랜잭션보다 먼저 끝나야 한다.");
        if (command.imageIds() != null) {
            loadOwnReview(memberId, reviewId);
            reviewImageAttachments.precheck(memberId, reviewId, command.imageIds());
        }
        return transaction.execute(status -> reviseLocked(memberId, reviewId, command));
    }

    @Transactional
    public void delete(long memberId, long reviewId) {
        SpotReview review = loadOwnReview(memberId, reviewId);
        reviewImageAttachments.replace(memberId, reviewId, List.of());
        spotReviewRepository.delete(review);
    }

    private long writeLocked(long memberId, long spotId, SpotReviewWriteCommand command) {
        activeSpotChecker.requireActive(spotId);
        Instant now = clock.instant();
        requireVisitedDate(command.visitedDate());
        requireValidBody(command.rating(), command.content());
        SpotReview review =
                SpotReview.write(spotId, memberId, command.visitedDate(), command.rating(), command.content(), now);
        long reviewId = save(review).getId();
        reviewImageAttachments.replace(memberId, reviewId, command.imageIds());
        return reviewId;
    }

    private SpotReviewItem reviseLocked(long memberId, long reviewId, SpotReviewReviseCommand command) {
        SpotReview review = loadOwnReview(memberId, reviewId);
        requireValidBody(command.rating(), command.content());
        review.revise(command.rating(), command.content(), clock.instant());
        if (command.imageIds() != null) {
            reviewImageAttachments.replace(memberId, reviewId, command.imageIds());
        }
        // 고친 내용을 MyBatis로 읽기 전에 DB에 반영한다.
        spotReviewRepository.flush();
        List<ImageView> images =
                reviewImageReader.readByReviewIds(List.of(reviewId)).getOrDefault(reviewId, List.of());
        return spotReviewMapper
                .selectById(reviewId)
                .map(row -> SpotReviewItem.from(row, images))
                .orElseThrow(BusinessException::notFound);
    }

    private SpotReview loadOwnReview(long memberId, long reviewId) {
        SpotReview review = spotReviewRepository.findById(reviewId).orElseThrow(BusinessException::notFound);
        review.requireWrittenBy(memberId);
        return review;
    }

    private SpotReview save(SpotReview review) {
        try {
            return spotReviewRepository.saveAndFlush(review);
        } catch (DataIntegrityViolationException e) {
            throw UniqueViolations.translate(e, UNIQUE_CONSTRAINT, ReviewErrorCode.SPOT_REVIEW_DUPLICATED);
        }
    }

    private static void requireVisitedDate(LocalDate visitedDate) {
        if (visitedDate == null) {
            throw invalidInput("방문일을 입력해 주세요.");
        }
    }

    private static void requireValidBody(int rating, String content) {
        if (rating < SpotReview.MIN_RATING || rating > SpotReview.MAX_RATING) {
            throw invalidInput("평점은 " + SpotReview.MIN_RATING + "~" + SpotReview.MAX_RATING + "이어야 해요.");
        }
        if (content == null || content.isBlank()) {
            throw invalidInput("후기 내용을 입력해 주세요.");
        }
        if (content.length() > SpotReview.CONTENT_MAX_LENGTH) {
            throw invalidInput("후기 내용은 " + SpotReview.CONTENT_MAX_LENGTH + "자 이하여야 해요.");
        }
    }

    private static BusinessException invalidInput(String message) {
        return new BusinessException(CommonErrorCode.INVALID_INPUT, message);
    }
}
