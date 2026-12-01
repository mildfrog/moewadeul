package com.moewadeul.basecamp.membership.application;

import static com.moewadeul.common.testsupport.BasecampFixture.aBasecamp;
import static com.moewadeul.common.testsupport.SpotFixture.aSpot;
import static org.assertj.core.api.Assertions.assertThat;

import com.moewadeul.basecamp.lifecycle.domain.BasecampErrorCode;
import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.testsupport.BasecampFixture;
import com.moewadeul.common.testsupport.IdentityVerificationFixture;
import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MemberFixture;
import com.moewadeul.common.testsupport.SpotFixture;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@Tag("concurrency")
@IntegrationTest
class BasecampApplyConcurrencyIntegrationTest {

    private static final int MAX_PENDING = 20;
    private static final int SAME_MEMBER_THREADS = 5;
    private static final Instant AT_DEFAULT_INSTANT = Instant.parse("2026-10-05T03:00:00Z");

    @Autowired
    private IdentityVerificationFixture identityVerificationFixture;

    @Autowired
    private BasecampFixture basecampFixture;

    @Autowired
    private SpotFixture spotFixture;

    @Autowired
    private MemberFixture memberFixture;

    @Autowired
    private BasecampApplyService basecampApplyService;

    @Autowired
    private JdbcTemplate jdbc;

    @RepeatedTest(5)
    @DisplayName(
            "[F-13][BC-07] 대기 신청이 19건일 때 서로 다른 회원 2명이 동시에 신청하면 1건만 성공하고 나머지는 BASECAMP_PENDING_LIMIT이며 대기 신청은 20건이다")
    void onlyOneOfTwoConcurrentApplicationsSucceedsAtNinteenPending() throws Exception {
        // given
        long basecampId = saveBasecamp();
        savePendingApplications(basecampId, MAX_PENDING - 1);
        List<Long> applicants = saveVerifiedMembers(2);

        // when
        List<Throwable> failures = runConcurrently(applicants, memberId -> apply(basecampId, memberId));

        // then
        assertThat(failures)
                .hasSize(1)
                .allSatisfy(failure -> assertErrorCode(failure, BasecampErrorCode.BASECAMP_PENDING_LIMIT));
        assertThat(pendingCount(basecampId)).isEqualTo(MAX_PENDING);
        assertThat(outboxEventCount()).isEqualTo(1);
    }

    @RepeatedTest(5)
    @DisplayName("[F-13][BC-07] 대기 신청이 15건일 때 서로 다른 회원 10명이 동시에 신청하면 5건만 성공하고 대기 신청은 20건을 넘지 않는다")
    void pendingNeverExceedsTwentyUnderManyConcurrentApplications() throws Exception {
        // given
        long basecampId = saveBasecamp();
        savePendingApplications(basecampId, MAX_PENDING - 5);
        List<Long> applicants = saveVerifiedMembers(10);

        // when
        List<Throwable> failures = runConcurrently(applicants, memberId -> apply(basecampId, memberId));

        // then
        assertThat(failures)
                .hasSize(5)
                .allSatisfy(failure -> assertErrorCode(failure, BasecampErrorCode.BASECAMP_PENDING_LIMIT));
        assertThat(pendingCount(basecampId)).isEqualTo(MAX_PENDING);
        assertThat(outboxEventCount()).isEqualTo(5);
    }

    @RepeatedTest(5)
    @DisplayName("[F-13][BC-07] 같은 회원이 같은 베이스캠프에 동시에 여러 번 신청하면 1건만 성공하고 나머지는 BASECAMP_ALREADY_APPLIED이며 신청 행은 1개다")
    void sameMemberAppliesOnlyOnce() throws Exception {
        // given
        long basecampId = saveBasecamp();
        long memberId = saveVerifiedMembers(1).get(0);

        // when
        List<Throwable> failures =
                runConcurrently(Collections.nCopies(SAME_MEMBER_THREADS, memberId), id -> apply(basecampId, id));

        // then
        assertThat(failures)
                .hasSize(SAME_MEMBER_THREADS - 1)
                .allSatisfy(failure -> assertErrorCode(failure, BasecampErrorCode.BASECAMP_ALREADY_APPLIED));
        assertThat(jdbc.queryForObject(
                        "SELECT COUNT(*) FROM basecamp_application WHERE basecamp_id = ? AND applicant_id = ?",
                        Integer.class,
                        basecampId,
                        memberId))
                .isEqualTo(1);
        assertThat(outboxEventCount()).isEqualTo(1);
    }

    private Object apply(long basecampId, long memberId) {
        return basecampApplyService.apply(new BasecampApplyCommand(basecampId, memberId, "같이 가요"));
    }

    private static void assertErrorCode(Throwable failure, BasecampErrorCode expected) {
        assertThat(failure)
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(expected));
    }

    private List<Long> saveVerifiedMembers(int count) {
        List<Long> ids = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            long memberId = memberFixture.save().getId();
            identityVerificationFixture.verify(memberId, AT_DEFAULT_INSTANT);
            ids.add(memberId);
        }
        return ids;
    }

    private long saveBasecamp() {
        long leaderId = memberFixture.save().getId();
        long spotId = spotFixture.insert(aSpot().name("개머리언덕"));
        long basecampId =
                basecampFixture.insert(aBasecamp(leaderId, spotId).capacity(6).createdAt(AT_DEFAULT_INSTANT));
        basecampFixture.insertMember(basecampId, leaderId, "LEADER", "ACTIVE", AT_DEFAULT_INSTANT);
        return basecampId;
    }

    private void savePendingApplications(long basecampId, int count) {
        for (int i = 0; i < count; i++) {
            basecampFixture.insertApplication(basecampId, memberFixture.save().getId(), "PENDING", AT_DEFAULT_INSTANT);
        }
    }

    private int pendingCount(long basecampId) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM basecamp_application WHERE basecamp_id = ? AND status = 'PENDING'",
                Integer.class,
                basecampId);
    }

    private int outboxEventCount() {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM outbox_event WHERE event_type = 'BASECAMP_APPLIED'", Integer.class);
    }

    private List<Throwable> runConcurrently(List<Long> memberIds, MemberAction action) throws Exception {
        int threads = memberIds.size();
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<Object>> futures = new ArrayList<>();
            for (long memberId : memberIds) {
                Callable<Object> task = () -> {
                    ready.countDown();
                    start.await();
                    return action.run(memberId);
                };
                futures.add(executor.submit(task));
            }
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            return collectFailures(futures);
        } finally {
            executor.shutdown();
            assertThat(executor.awaitTermination(30, TimeUnit.SECONDS)).isTrue();
        }
    }

    private List<Throwable> collectFailures(List<Future<Object>> futures) throws InterruptedException {
        List<Throwable> failures = new ArrayList<>();
        for (Future<Object> future : futures) {
            try {
                future.get(30, TimeUnit.SECONDS);
            } catch (ExecutionException e) {
                failures.add(e.getCause());
            } catch (TimeoutException e) {
                failures.add(e);
            }
        }
        return failures;
    }

    @FunctionalInterface
    private interface MemberAction {
        Object run(long memberId) throws Exception;
    }
}
