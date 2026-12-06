package com.moewadeul.content.comment.infrastructure;

import static com.moewadeul.common.testsupport.CommunityCommentRowFixture.aCommunityCommentRow;
import static com.moewadeul.common.testsupport.CommunityPostRowFixture.aCommunityPostRow;
import static org.assertj.core.api.Assertions.assertThat;

import com.moewadeul.common.testsupport.CommunityCommentRowFixture;
import com.moewadeul.common.testsupport.CommunityCommentRowFixture.NewCommunityComment;
import com.moewadeul.common.testsupport.CommunityPostRowFixture;
import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MapperExplain;
import com.moewadeul.common.testsupport.MemberRepositoryFixture;
import com.moewadeul.content.post.domain.CommunityPostListCondition;
import com.moewadeul.content.post.infrastructure.CommunityPostMapper;
import com.moewadeul.content.post.infrastructure.CommunityPostRow;
import com.moewadeul.program.enrollment.application.ProgramApplyFixture;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.mysql.MySQLContainer;

@IntegrationTest
class CommunityCommentIndexIntegrationTest {

    private static final String TOP_LEVEL_SQL = "SELECT c.id FROM community_comment c"
            + " WHERE c.post_id = ? AND c.parent_id IS NULL ORDER BY c.id ASC LIMIT 21";

    private static final int COMMENTS_PER_POST = 300;

    @Autowired
    private CommunityCommentMapper mapper;

    @Autowired
    private CommunityPostMapper postMapper;

    @Autowired
    private SqlSessionFactory sqlSessionFactory;

    @Autowired
    private MySQLContainer mysql;

    @Autowired
    private MemberRepositoryFixture memberRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private CommunityPostRowFixture postFixture;

    @Autowired
    private CommunityCommentRowFixture commentFixture;

    @Test
    @DisplayName("글 목록의 댓글 수는 통계가 (post_id, parent_id) 쪽으로 기울어도 (post_id, status) 인덱스만 읽고 센다")
    void activeCommentCountReadsOnlyPostStatusIndexEvenWhenStatisticsFavorPostParent() throws SQLException {
        // given
        long busy = seedPostsWithComments();
        jdbc.execute("ANALYZE TABLE community_comment");
        tiltStatisticsTowardPostParent();

        // when
        Map<String, Object> plan = new MapperExplain(sqlSessionFactory, jdbc)
                .rowOf(
                        "c",
                        CommunityPostMapper.class,
                        "selectActive",
                        Map.of(
                                "condition",
                                new CommunityPostListCondition(null, null, null, null, null, null),
                                "limit",
                                21));
        List<CommunityPostRow> firstPage =
                postMapper.selectActive(new CommunityPostListCondition(null, null, null, null, null, null), 21);

        // then
        assertThat(plan.get("key")).isEqualTo("idx_community_comment_post_status");
        assertThat((String) plan.get("Extra")).contains("Using index");
        assertThat(firstPage)
                .filteredOn(row -> row.postId() == busy)
                .extracting(CommunityPostRow::commentCount)
                .containsExactly((long) COMMENTS_PER_POST * 9 / 10);
    }

    @AfterEach
    void restoreStatistics() {
        jdbc.execute("ANALYZE TABLE community_comment");
    }

    @Test
    @DisplayName("댓글 목록은 (post_id, parent_id) 인덱스로 글 한 건의 최상위 댓글을 id 순서대로 정렬 없이 읽는다")
    void topLevelCommentsAreReadInIdOrderThroughPostParentIndex() {
        // given
        long busy = seedPostsWithComments();
        jdbc.execute("ANALYZE TABLE community_comment");

        // when
        Map<String, Object> plan = jdbc.queryForMap("EXPLAIN " + TOP_LEVEL_SQL, busy);
        List<CommunityCommentRow> firstPage = mapper.selectTopLevel(busy, 0, 21);

        // then
        assertThat(plan.get("key")).isEqualTo("idx_community_comment_post_parent");
        assertThat((String) plan.get("Extra")).doesNotContain("filesort");
        assertThat(firstPage)
                .extracting(CommunityCommentRow::commentId)
                .isSorted()
                .hasSize(21);
    }

    private long seedPostsWithComments() {
        long member = new ProgramApplyFixture(jdbc, memberRepository).saveMember();
        long busy = insertPost(member);
        long other = insertPost(member);
        List<NewCommunityComment> rows = new ArrayList<>();
        for (long post : List.of(busy, other)) {
            for (int i = 0; i < COMMENTS_PER_POST; i++) {
                rows.add(aCommunityCommentRow(post, member).status(i % 10 == 0 ? "DELETED" : "ACTIVE"));
            }
        }
        commentFixture.insertAll(rows);
        return busy;
    }

    // #1206: 글 하나의 평균 댓글 수로 추정하면 두 인덱스의 비용이 거의 같아, 실제 데이터에서 통계가 조금만 흔들려도 (post_id, parent_id)를 골랐다.
    private void tiltStatisticsTowardPostParent() throws SQLException {
        try (Connection root = DriverManager.getConnection(mysql.getJdbcUrl(), "root", mysql.getPassword());
                PreparedStatement update = root.prepareStatement(
                        "UPDATE mysql.innodb_index_stats SET stat_value = ? WHERE database_name = DATABASE()"
                                + " AND table_name = 'community_comment' AND index_name = ? AND stat_name = 'n_diff_pfx01'");
                Statement statement = root.createStatement()) {
            update.setLong(1, 2_000_000);
            update.setString(2, "idx_community_comment_post_parent");
            update.executeUpdate();
            update.setLong(1, 2);
            update.setString(2, "idx_community_comment_post_status");
            update.executeUpdate();
            statement.execute("FLUSH TABLE community_comment");
        }
    }

    private long insertPost(long member) {
        return postFixture.insert(aCommunityPostRow(member));
    }
}
