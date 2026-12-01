package com.moewadeul.common.testsupport;

import static com.moewadeul.common.testsupport.RowInserts.insertReturningId;
import static com.moewadeul.common.testsupport.RowInserts.utc;

import java.time.Instant;
import org.springframework.jdbc.core.JdbcTemplate;

public class CompanionReviewRowFixture {

    private static final String INSERT =
            "INSERT INTO companion_review (basecamp_id, reviewer_id, reviewee_id, rejoin_wanted, comment, hidden_at,"
                    + " created_at) VALUES (?, ?, ?, ?, ?, ?, COALESCE(?, NOW(6)))";

    private final JdbcTemplate jdbc;

    public CompanionReviewRowFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public static NewCompanionReview aCompanionReview(long basecampId, long reviewerId, long revieweeId) {
        return new NewCompanionReview(basecampId, reviewerId, revieweeId);
    }

    public long insert(NewCompanionReview review) {
        return insertReturningId(jdbc, INSERT, new Object[] {
            review.basecampId,
            review.reviewerId,
            review.revieweeId,
            review.rejoinWanted,
            review.comment,
            utc(review.hiddenAt),
            utc(review.createdAt)
        });
    }

    public void insertTag(long reviewId, String tag) {
        jdbc.update("INSERT INTO companion_review_tag (review_id, tag) VALUES (?, ?)", reviewId, tag);
    }

    public static final class NewCompanionReview {

        private final long basecampId;
        private final long reviewerId;
        private final long revieweeId;
        private boolean rejoinWanted = true;
        private String comment;
        private Instant hiddenAt;
        private Instant createdAt;

        private NewCompanionReview(long basecampId, long reviewerId, long revieweeId) {
            this.basecampId = basecampId;
            this.reviewerId = reviewerId;
            this.revieweeId = revieweeId;
        }

        public NewCompanionReview rejoinWanted(boolean rejoinWanted) {
            this.rejoinWanted = rejoinWanted;
            return this;
        }

        public NewCompanionReview comment(String comment) {
            this.comment = comment;
            return this;
        }

        public NewCompanionReview hiddenAt(Instant hiddenAt) {
            this.hiddenAt = hiddenAt;
            return this;
        }

        public NewCompanionReview createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }
    }
}
