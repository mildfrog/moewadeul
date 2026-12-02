package com.moewadeul.spotdetail.page.presentation;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.moewadeul.spot.bakji.domain.BakjiSignalLevel;
import com.moewadeul.spot.park.presentation.ParkWarningResponse;
import com.moewadeul.spot.place.domain.SpotType;
import com.moewadeul.spot.publicspot.domain.PublicSpotOperatingStatus;
import com.moewadeul.spot.publicspot.domain.PublicSpotSource;
import com.moewadeul.spotdetail.page.application.SpotDetailView;
import com.moewadeul.spotdetail.page.application.SpotRecentReviewView;
import com.moewadeul.spotdetail.page.domain.SpotBakjiDetail;
import com.moewadeul.spotdetail.page.domain.SpotExpectedPeople;
import com.moewadeul.spotdetail.page.domain.SpotFacilities;
import com.moewadeul.spotdetail.page.domain.SpotJoinCondition;
import com.moewadeul.spotdetail.page.domain.SpotPublicDetail;
import com.moewadeul.spotdetail.page.domain.SpotRating;
import com.moewadeul.spotdetail.page.domain.SpotRecruitingBasecamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.jspecify.annotations.Nullable;

record SpotDetailResponse(
        long spotId,
        SpotType type,
        String name,
        double lat,
        double lng,
        @Nullable String address,
        @Nullable Bakji bakji,
        @Nullable PublicDetail publicDetail,
        ParkWarningResponse parkWarning,
        Rating rating,
        List<RecentReview> recentReviews,
        List<ExpectedPeople> expectedPeople,
        List<RecruitingBasecamp> recruitingBasecamps) {

    static SpotDetailResponse from(SpotDetailView detail) {
        return new SpotDetailResponse(
                detail.spotId(),
                detail.type(),
                detail.name(),
                detail.lat(),
                detail.lng(),
                detail.address(),
                detail.bakji() == null ? null : Bakji.from(detail.bakji()),
                detail.publicDetail() == null ? null : PublicDetail.from(detail.publicDetail()),
                ParkWarningResponse.from(detail.parkWarning()),
                Rating.from(detail.rating()),
                detail.recentReviews().stream().map(RecentReview::from).toList(),
                detail.expectedPeople().stream().map(ExpectedPeople::from).toList(),
                detail.recruitingBasecamps().stream()
                        .map(RecruitingBasecamp::from)
                        .toList());
    }

    public record ExpectedPeople(LocalDate date, int count) {

        static ExpectedPeople from(SpotExpectedPeople expectedPeople) {
            return new ExpectedPeople(expectedPeople.date(), expectedPeople.count());
        }
    }

    public record RecruitingBasecamp(
            long basecampId,
            String title,
            LocalDate startDate,
            LocalDate endDate,
            int capacity,
            int headcount,
            JoinCondition joinCondition) {

        static RecruitingBasecamp from(SpotRecruitingBasecamp basecamp) {
            return new RecruitingBasecamp(
                    basecamp.basecampId(),
                    basecamp.title(),
                    basecamp.startDate(),
                    basecamp.endDate(),
                    basecamp.capacity(),
                    basecamp.headcount(),
                    JoinCondition.from(basecamp.joinCondition()));
        }
    }

    public record JoinCondition(
            @Nullable Integer minTrustLevel,
            @Nullable Integer ageGroupMin,
            @Nullable Integer ageGroupMax,
            boolean sameGenderOnly) {

        static JoinCondition from(SpotJoinCondition condition) {
            return new JoinCondition(
                    condition.minTrustLevel(),
                    condition.ageGroupMin(),
                    condition.ageGroupMax(),
                    condition.sameGenderOnly());
        }
    }

    public record Bakji(
            @Nullable String description,
            boolean hasWater,
            boolean hasToilet,
            @Nullable BakjiSignalLevel signalLevel,
            long confirmationCount,
            Reporter reporter,
            @JsonInclude(JsonInclude.Include.NON_NULL) String notice) {

        static Bakji from(SpotBakjiDetail bakji) {
            return new Bakji(
                    bakji.description(),
                    bakji.hasWater(),
                    bakji.hasToilet(),
                    bakji.signalLevel(),
                    bakji.confirmationCount(),
                    new Reporter(bakji.reporterId(), bakji.reporterNickname()),
                    bakji.notice());
        }
    }

    public record Reporter(long memberId, String nickname) {}

    public record PublicDetail(
            PublicSpotSource source,
            @Nullable String category,
            @Nullable Facilities facilities,
            @Nullable String phone,
            @Nullable String homepage,
            @Nullable LocalDate sourceDate,
            @Nullable Instant checkedAt,
            @Nullable PublicSpotOperatingStatus operatingStatus,
            @Nullable LocalDate closedFrom,
            @Nullable LocalDate closedUntil,
            boolean closedNow) {

        static PublicDetail from(SpotPublicDetail detail) {
            return new PublicDetail(
                    detail.source(),
                    detail.category(),
                    detail.facilities() == null ? null : Facilities.from(detail.facilities()),
                    detail.phone(),
                    detail.homepage(),
                    detail.sourceDate(),
                    detail.checkedAt(),
                    detail.operatingStatus(),
                    detail.closedFrom(),
                    detail.closedUntil(),
                    detail.closedNow());
        }
    }

    public record Facilities(
            @Nullable String toiletCount,
            @Nullable String showerCount,
            @Nullable String sinkCount,
            @Nullable String brazier,
            @Nullable String amenities,
            @Nullable String amenitiesEtc,
            @Nullable String nearbyFacilities,
            @Nullable String nearbyFacilitiesEtc,
            @Nullable String petPolicy) {

        static Facilities from(SpotFacilities facilities) {
            return new Facilities(
                    facilities.toiletCount(),
                    facilities.showerCount(),
                    facilities.sinkCount(),
                    facilities.brazier(),
                    facilities.amenities(),
                    facilities.amenitiesEtc(),
                    facilities.nearbyFacilities(),
                    facilities.nearbyFacilitiesEtc(),
                    facilities.petPolicy());
        }
    }

    public record Rating(@Nullable Double average, long count) {

        static Rating from(SpotRating rating) {
            return new Rating(rating.average(), rating.count());
        }
    }

    public record Author(long memberId, String nickname) {}

    public record RecentReview(
            long reviewId,
            Author author,
            LocalDate visitedDate,
            int rating,
            String content,
            List<Image> images,
            Instant createdAt) {

        static RecentReview from(SpotRecentReviewView review) {
            return new RecentReview(
                    review.reviewId(),
                    new Author(review.authorId(), review.authorNickname()),
                    review.visitedDate(),
                    review.rating(),
                    review.content(),
                    review.images().stream()
                            .map(image -> new Image(image.imageId(), image.url()))
                            .toList(),
                    review.createdAt());
        }

        public record Image(long imageId, String url) {}
    }
}
