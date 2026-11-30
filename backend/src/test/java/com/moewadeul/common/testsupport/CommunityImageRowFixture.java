package com.moewadeul.common.testsupport;

import static com.moewadeul.common.testsupport.RowInserts.insertReturningId;
import static com.moewadeul.common.testsupport.RowInserts.utc;

import java.time.Instant;
import org.springframework.jdbc.core.JdbcTemplate;

public class CommunityImageRowFixture {

    private static final String INSERT =
            "INSERT INTO community_image (member_id, post_id, object_key, content_type, size_bytes, display_order,"
                    + " created_at) VALUES (?, ?, ?, 'image/jpeg', 1000, ?, COALESCE(?, NOW(6)))";

    private final JdbcTemplate jdbc;

    public CommunityImageRowFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public static NewCommunityImage aCommunityImageRow(long memberId, String objectKey) {
        return new NewCommunityImage(memberId, objectKey);
    }

    public long insert(NewCommunityImage image) {
        return insertReturningId(jdbc, INSERT, new Object[] {
            image.memberId, image.postId, image.objectKey, image.displayOrder, utc(image.createdAt)
        });
    }

    public static final class NewCommunityImage {

        private final long memberId;
        private final String objectKey;
        private Long postId;
        private Integer displayOrder;
        private Instant createdAt;

        private NewCommunityImage(long memberId, String objectKey) {
            this.memberId = memberId;
            this.objectKey = objectKey;
        }

        public NewCommunityImage attachedTo(long postId, int displayOrder) {
            this.postId = postId;
            this.displayOrder = displayOrder;
            return this;
        }

        public NewCommunityImage createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }
    }
}
