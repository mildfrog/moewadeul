package com.moewadeul.notification.event.infrastructure;

import static com.moewadeul.common.testsupport.NotificationRowFixture.aNotification;
import static com.moewadeul.member.account.domain.MemberBuilder.aMember;
import static org.assertj.core.api.Assertions.assertThat;

import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MemberRepositoryFixture;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.common.testsupport.NotificationRowFixture;
import com.moewadeul.common.testsupport.NotificationRowFixture.NewNotification;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

@Tag("concurrency")
@IntegrationTest
class NotificationMailPickLockIntegrationTest {

    private static final Instant NOW = MutableClock.DEFAULT_INSTANT;
    private static final int MEMBERS = 50;
    private static final int PENDING = 300;
    private static final int BATCH = 20;

    @Autowired
    private NotificationMailMapper mapper;

    @Autowired
    private MemberRepositoryFixture memberRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private NotificationRowFixture notificationFixture;

    @Test
    @DisplayName("[F-20][NFR-04] 알림 설정 행이 하나도 없어도, 메일을 집은 트랜잭션은 집은 묶음만 잠가서 다른 트랜잭션이 다음 묶음을 집는다")
    void pickLocksOnlyPickedBatchEvenWithoutNotificationSettings() throws Exception {
        // given
        seedPendingMails();
        CountDownLatch picked = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);

        // when
        CompletableFuture<List<Long>> first =
                CompletableFuture.supplyAsync(() -> transactionTemplate.execute(status -> {
                    List<Long> ids = ids(mapper.selectDueForUpdate(NOW, BATCH, false, true));
                    picked.countDown();
                    await(release);
                    return ids;
                }));
        assertThat(picked.await(30, TimeUnit.SECONDS)).isTrue();
        List<Long> second =
                transactionTemplate.execute(status -> ids(mapper.selectDueForUpdate(NOW, BATCH, false, true)));
        release.countDown();
        List<Long> firstIds = first.get(30, TimeUnit.SECONDS);

        // then
        assertThat(firstIds).hasSize(BATCH).isSorted();
        assertThat(second).hasSize(BATCH).isSorted().doesNotContainAnyElementsOf(firstIds);
    }

    private void seedPendingMails() {
        List<Long> members = new ArrayList<>();
        for (int i = 0; i < MEMBERS; i++) {
            members.add(memberRepository.saveAndFlush(aMember().build()).getId());
        }
        List<NewNotification> rows = new ArrayList<>();
        for (int i = 0; i < PENDING; i++) {
            rows.add(aNotification(members.get(i % MEMBERS))
                    .dedupKey("pick-" + i)
                    .emailStatus("PENDING"));
        }
        notificationFixture.insertAll(rows);
        jdbc.execute("ANALYZE TABLE notification, notification_setting, member");
    }

    private static List<Long> ids(List<NotificationMailRow> rows) {
        return rows.stream().map(NotificationMailRow::notificationId).toList();
    }

    private static void await(CountDownLatch latch) {
        try {
            latch.await(30, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
