package com.moewadeul.spotdetail.page.application;

import com.moewadeul.spot.park.domain.SpotParkWarning;
import com.moewadeul.spot.place.domain.SpotType;
import com.moewadeul.spotdetail.page.domain.SpotBakjiDetail;
import com.moewadeul.spotdetail.page.domain.SpotExpectedPeople;
import com.moewadeul.spotdetail.page.domain.SpotPublicDetail;
import com.moewadeul.spotdetail.page.domain.SpotRating;
import com.moewadeul.spotdetail.page.domain.SpotRecruitingBasecamp;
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
