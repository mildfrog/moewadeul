package com.moewadeul.spot.detail.application;

import com.moewadeul.spot.detail.domain.SpotBakjiDetail;
import com.moewadeul.spot.detail.domain.SpotExpectedPeople;
import com.moewadeul.spot.detail.domain.SpotPublicDetail;
import com.moewadeul.spot.detail.domain.SpotRating;
import com.moewadeul.spot.detail.domain.SpotRecruitingBasecamp;
import com.moewadeul.spot.park.domain.SpotParkWarning;
import com.moewadeul.spot.place.domain.SpotType;
import java.util.List;

public record SpotDetailView(
        long spotId,
        SpotType type,
        String name,
        double lat,
        double lng,
        String address,
        SpotParkWarning parkWarning,
        SpotBakjiDetail bakji,
        SpotPublicDetail publicDetail,
        SpotRating rating,
        List<SpotRecentReviewView> recentReviews,
        List<SpotExpectedPeople> expectedPeople,
        List<SpotRecruitingBasecamp> recruitingBasecamps) {}
