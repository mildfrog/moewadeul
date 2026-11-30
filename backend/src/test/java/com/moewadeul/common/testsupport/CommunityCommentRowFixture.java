package com.moewadeul.common.testsupport;

import static com.moewadeul.common.testsupport.RowInserts.insertReturningId;
import static com.moewadeul.common.testsupport.RowInserts.utc;

import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;

public class CommunityCommentRowFixture {

    private static final String INSERT =
            "INSERT INTO community_comment (post_id, member_id, content, status, created_at, updated_at)"
                    + " VALUES (?, ?, ?, ?, COALESCE(?, NOW(6)), COALESCE(?, NOW(6)))";

    private final JdbcTemplate jdbc;

    public CommunityCommentRowFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public static NewCommunityComment aCommunityCommentRow(long postId, long memberId) {
        return new NewCommunityComment(postId, memberId);
    }

    public long insert(NewCommunityComment comment) {
        return insertReturningId(jdbc, INSERT, comment.args());
    }

    public void insertAll(List<NewCommunityComment> comments) {
        jdbc.batchUpdate(
                INSERT, comments.stream().map(NewCommunityComment::args).toList());
    }

    public static final class NewCommunityComment {

        private final long postId;
        private final long memberId;
        private String content = "댓글";
        private String status = "ACTIVE";
        private Instant createdAt;
        private Instant updatedAt;

        private NewCommunityComment(long postId, long memberId) {
            this.postId = postId;
            this.memberId = memberId;
        }

        public NewCommunityComment content(String content) {
            this.content = content;
            return this;
        }

        public NewCommunityComment status(String status) {
            this.status = status;
            return this;
        }

        public NewCommunityComment createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public NewCommunityComment updatedAt(Instant updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }

        private Object[] args() {
            return new Object[] {postId, memberId, content, status, utc(createdAt), utc(updatedAt)};
        }
    }
}
