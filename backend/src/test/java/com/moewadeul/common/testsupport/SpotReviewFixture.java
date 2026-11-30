package com.moewadeul.common.testsupport;

import java.time.LocalDate;
import org.springframework.jdbc.core.JdbcTemplate;

public class SpotReviewFixture {

    private final JdbcTemplate jdbc;

    public SpotReviewFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public static NewSpotReview aSpotReview(long spotId, long memberId) {
        return new NewSpotReview(spotId, memberId);
    }

    public void insert(NewSpotReview review) {
        jdbc.update(
                "INSERT INTO spot_review (spot_id, member_id, visited_date, rating, content, created_at, updated_at)"
                        + " VALUES (?, ?, ?, ?, ?, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))",
                review.spotId,
                review.memberId,
                review.visitedDate,
                review.rating,
                review.content);
    }

    public static final class NewSpotReview {

        private final long spotId;
        private final long memberId;
        private LocalDate visitedDate = LocalDate.of(2026, 10, 1);
        private int rating = 5;
        private String content = "후기";

        private NewSpotReview(long spotId, long memberId) {
            this.spotId = spotId;
            this.memberId = memberId;
        }

        public NewSpotReview visitedDate(LocalDate visitedDate) {
            this.visitedDate = visitedDate;
            return this;
        }

        public NewSpotReview rating(int rating) {
            this.rating = rating;
            return this;
        }

        public NewSpotReview content(String content) {
            this.content = content;
            return this;
        }
    }
}
