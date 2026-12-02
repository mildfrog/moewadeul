package com.moewadeul.content.review.application;

import static com.moewadeul.common.testsupport.SpotReviewFixture.aSpotReview;
import static com.moewadeul.member.account.domain.MemberBuilder.aMember;
import static org.assertj.core.api.Assertions.assertThat;

import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MemberRepositoryFixture;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.common.testsupport.SpotReviewFixture;
import com.moewadeul.spot.place.domain.GeoPoint;
import com.moewadeul.spot.place.domain.ParkAreaJudgement;
import com.moewadeul.spot.place.domain.Spot;
import com.moewadeul.spot.place.domain.SpotRepository;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class SpotReviewIndexIntegrationTest {

    private static final String RATING_PER_MEMBER_SQL =
            "SELECT COUNT(*) AS review_count, AVG(r.rating) AS member_average"
                    + " FROM spot_review r WHERE r.spot_id = ? GROUP BY r.member_id";

    private static final int MEMBERS = 30;
    private static final int REVIEWS_PER_MEMBER = 10;
    private static final LocalDate FIRST_VISIT = LocalDate.of(2026, 1, 1);

    @Autowired
    private SpotReviewFixture spotReviewFixture;

    @Autowired
    private SpotRepository spotRepository;

    @Autowired
    private MemberRepositoryFixture memberRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    @DisplayName("[F-05][F-10] 회원별 평균 평점을 낼 때 MySQL은 (spot_id, member_id, rating) 인덱스만 읽고 후기 행을 다시 읽지 않는다")
    void ratingPerMemberReadsOnlySpotMemberRatingIndex() {
        // given
        long spotId = saveSpot();
        for (int m = 0; m < MEMBERS; m++) {
            long memberId = memberRepository.saveAndFlush(aMember().build()).getId();
            insertReviews(spotId, memberId);
        }
        jdbc.execute("ANALYZE TABLE spot_review");

        // when
        Map<String, Object> plan = jdbc.queryForMap("EXPLAIN " + RATING_PER_MEMBER_SQL, spotId);

        // then
        assertThat(plan.get("key")).isEqualTo("idx_spot_review_spot_member_rating");
        assertThat((String) plan.get("Extra")).contains("Using index");
    }

    private void insertReviews(long spotId, long memberId) {
        for (int i = 0; i < REVIEWS_PER_MEMBER; i++) {
            spotReviewFixture.insert(aSpotReview(spotId, memberId)
                    .visitedDate(FIRST_VISIT.plusDays(i))
                    .rating(i % 5 + 1));
        }
    }

    private long saveSpot() {
        Spot spot = Spot.bakji(
                "능선 끝 평지",
                new GeoPoint(37.25, 127.25),
                ParkAreaJudgement.outside(MutableClock.DEFAULT_INSTANT),
                MutableClock.DEFAULT_INSTANT);
        return spotRepository.save(spot).getId();
    }
}
