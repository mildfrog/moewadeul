package com.moewadeul.notification.inbox.application;

import static com.moewadeul.common.testsupport.NotificationRowFixture.aNotification;
import static com.moewadeul.member.account.domain.MemberBuilder.aMember;
import static org.assertj.core.api.Assertions.assertThat;

import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MemberRepositoryFixture;
import com.moewadeul.common.testsupport.NotificationRowFixture;
import com.moewadeul.common.testsupport.NotificationRowFixture.NewNotification;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class NotificationIndexIntegrationTest {

    private static final String COUNT_UNREAD_SQL =
            "SELECT COUNT(n.id) FROM notification n WHERE n.member_id = ? AND n.read_at IS NULL";

    private static final int READ_NOTIFICATIONS = 300;
    private static final int UNREAD_NOTIFICATIONS = 5;

    @Autowired
    private MemberRepositoryFixture memberRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private NotificationRowFixture notificationFixture;

    @Test
    @DisplayName("[F-20] 안 읽은 알림 수를 셀 때 MySQL은 (member_id, read_at) 인덱스만 읽고 알림 행을 다시 읽지 않는다")
    void unreadCountReadsOnlyMemberReadIndex() {
        // given
        long memberId = memberRepository.saveAndFlush(aMember().build()).getId();
        insertNotifications(memberId, READ_NOTIFICATIONS, true);
        insertNotifications(memberId, UNREAD_NOTIFICATIONS, false);
        jdbc.execute("ANALYZE TABLE notification");

        // when
        Map<String, Object> plan = jdbc.queryForMap("EXPLAIN " + COUNT_UNREAD_SQL, memberId);
        Long unread = jdbc.queryForObject(COUNT_UNREAD_SQL, Long.class, memberId);

        // then
        assertThat(plan.get("key")).isEqualTo("idx_notification_member_read");
        assertThat((String) plan.get("Extra")).contains("Using index");
        assertThat(unread).isEqualTo(UNREAD_NOTIFICATIONS);
    }

    private void insertNotifications(long memberId, int count, boolean read) {
        List<NewNotification> rows = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            rows.add(aNotification(memberId)
                    .dedupKey("index-" + read + "-" + i)
                    .readAt(read ? Instant.now() : null)
                    .emailStatus("SENT"));
        }
        notificationFixture.insertAll(rows);
    }
}
