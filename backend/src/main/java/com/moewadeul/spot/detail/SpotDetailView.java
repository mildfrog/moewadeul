package com.moewadeul.spot.detail;

import com.moewadeul.spot.park.SpotParkWarning;
import com.moewadeul.spot.place.SpotType;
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
