package com.moewadeul.spot.detail.application;

import com.moewadeul.common.image.application.ImageView;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public class SpotDetailQueryFixture {

    private final SpotDetailQueryService spotDetailQueryService;

    SpotDetailQueryFixture(SpotDetailQueryService spotDetailQueryService) {
        this.spotDetailQueryService = spotDetailQueryService;
    }

    public Detail find(long spotId) {
        SpotDetailView view = spotDetailQueryService.findDetail(spotId);
        return new Detail(
                view.spotId(),
                new Rating(view.rating().average(), view.rating().count()),
                view.recentReviews().stream()
                        .map(review -> new RecentReview(
                                review.reviewId(),
                                review.authorId(),
                                review.authorNickname(),
                                review.visitedDate(),
                                review.rating(),
                                review.content(),
                                review.images(),
                                review.createdAt()))
                        .toList());
    }

    public record Detail(long spotId, Rating rating, List<RecentReview> recentReviews) {}

    public record Rating(Double average, long count) {}

    public record RecentReview(
            long reviewId,
            long authorId,
            String authorNickname,
            LocalDate visitedDate,
            int rating,
            String content,
            List<ImageView> images,
            Instant createdAt) {}
}
