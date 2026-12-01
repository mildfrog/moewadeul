package com.moewadeul.common.testsupport;

import static com.moewadeul.common.testsupport.RowInserts.insertReturningId;
import static com.moewadeul.common.testsupport.RowInserts.utc;

import java.time.Instant;
import org.springframework.jdbc.core.JdbcTemplate;

public class CommunityPostRowFixture {

    private static final String INSERT =
            "INSERT INTO community_post (member_id, title, content, status, created_at, updated_at)"
                    + " VALUES (?, ?, ?, ?, COALESCE(?, NOW(6)), COALESCE(?, NOW(6)))";

    private final JdbcTemplate jdbc;

    public CommunityPostRowFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public static NewCommunityPost aCommunityPostRow(long memberId) {
        return new NewCommunityPost(memberId);
    }

    public long insert(NewCommunityPost post) {
        return insertReturningId(jdbc, INSERT, new Object[] {
            post.memberId, post.title, post.content, post.status, utc(post.createdAt), utc(post.updatedAt)
        });
    }

    public static final class NewCommunityPost {

        private final long memberId;
        private String title = "제목";
        private String content = "본문";
        private String status = "ACTIVE";
        private Instant createdAt;
        private Instant updatedAt;

        private NewCommunityPost(long memberId) {
            this.memberId = memberId;
        }

        public NewCommunityPost content(String content) {
            this.content = content;
            return this;
        }

        public NewCommunityPost status(String status) {
            this.status = status;
            return this;
        }

        public NewCommunityPost createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public NewCommunityPost updatedAt(Instant updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }
    }
}
