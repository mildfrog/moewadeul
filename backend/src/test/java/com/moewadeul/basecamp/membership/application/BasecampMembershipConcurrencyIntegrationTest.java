package com.moewadeul.basecamp.membership.application;

import static com.moewadeul.common.testsupport.BasecampFixture.aBasecamp;
import static com.moewadeul.common.testsupport.SpotFixture.aSpot;
import static org.assertj.core.api.Assertions.assertThat;

import com.moewadeul.basecamp.lifecycle.domain.KickReason;
import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.CommonErrorCode;
import com.moewadeul.common.testsupport.BasecampFixture;
import com.moewadeul.common.testsupport.IdentityVerificationFixture;
import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MemberFixture;
import com.moewadeul.common.testsupport.SpotFixture;
import java.time.Instant;
import java.util.ArrayList;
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
class BasecampMembershipConcurrencyIntegrationTest {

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
    private BasecampMembershipService basecampMembershipService;

    @Autowired
    private BasecampApprovalService basecampApprovalService;

    @Autowired
    private JdbcTemplate jdbc;

    @RepeatedTest(5)
    @DisplayName(
            "[F-13][BC-22] 같은 멤버를 강퇴하는 요청과 그 멤버의 탈퇴가 동시에 오면 1건만 성공하고 나머지는 NOT_FOUND이며, 인원은 1명만 줄고 자동 마감은 한 번만 다시 열린다")
    void kickAndLeaveOfSameMemberSucceedOnce() throws Exception {
        // given
        Scenario scenario = saveFullBasecamp();
        List<Callable<Object>> tasks = List.of(
                () -> {
                    basecampMembershipService.kick(
                            scenario.basecampId(), scenario.memberId(), scenario.leaderId(), KickReason.OTHER);
                    return null;
                },
                () -> {
                    basecampMembershipService.leave(scenario.basecampId(), scenario.memberId());
                    return null;
                });

        // when
        List<Throwable> failures = runConcurrently(tasks);

        // then
        assertThat(failures)
                .hasSize(1)
                .allSatisfy(failure -> assertThat(failure)
                        .isInstanceOfSatisfying(
                                BusinessException.class,
                                e -> assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.NOT_FOUND)));
        String memberStatus = jdbc.queryForObject(
                "SELECT status FROM basecamp_member WHERE basecamp_id = ? AND member_id = ?",
                String.class,
                scenario.basecampId(),
                scenario.memberId());
        assertThat(memberStatus).isIn("LEFT", "KICKED");
        assertThat(activeMemberCount(scenario.basecampId())).isEqualTo(2);
        assertThat(jdbc.queryForMap("SELECT status, closed_reason FROM basecamp WHERE id = ?", scenario.basecampId()))
                .containsEntry("status", "RECRUITING")
                .containsEntry("closed_reason", null);
        assertThat(eventCount("BASECAMP_KICKED")).isEqualTo("KICKED".equals(memberStatus) ? 1 : 0);
    }

    @RepeatedTest(5)
    @DisplayName("[F-13][BC-08] 멤버의 탈퇴와 그 자리를 채우는 승인이 동시에 오면 둘 다 성공하고 ACTIVE 멤버는 정원을 넘지 않으며 모집 중으로 끝난다")
    void leaveAndApprovalIntoFreedSeatBothSucceed() throws Exception {
        // given
        Scenario scenario = saveRecruitingBasecampWithPendingApplication();
        List<Callable<Object>> tasks = List.of(
                () -> {
                    basecampMembershipService.leave(scenario.basecampId(), scenario.memberId());
                    return null;
                },
                () -> basecampApprovalService.approve(
                        scenario.basecampId(), scenario.applicationId(), scenario.leaderId()));

        // when
        List<Throwable> failures = runConcurrently(tasks);

        // then
        assertThat(failures).isEmpty();
        assertThat(activeMemberCount(scenario.basecampId())).isEqualTo(2);
        assertThat(jdbc.queryForMap("SELECT status, closed_reason FROM basecamp WHERE id = ?", scenario.basecampId()))
                .containsEntry("status", "RECRUITING")
                .containsEntry("closed_reason", null);
        assertThat(jdbc.queryForObject(
                        "SELECT status FROM basecamp_member WHERE basecamp_id = ? AND member_id = ?",
                        String.class,
                        scenario.basecampId(),
                        scenario.memberId()))
                .isEqualTo("LEFT");
    }

    private Scenario saveFullBasecamp() {
        long leaderId = memberFixture.save().getId();
        long basecampId = saveBasecamp(leaderId, "CLOSED", "AUTO_FULL");
        basecampFixture.insertMember(basecampId, leaderId, "LEADER", "ACTIVE", AT_DEFAULT_INSTANT);
        long memberId = saveVerifiedMember();
        basecampFixture.insertMember(basecampId, memberId, "MEMBER", "ACTIVE", AT_DEFAULT_INSTANT);
        basecampFixture.insertMember(basecampId, saveVerifiedMember(), "MEMBER", "ACTIVE", AT_DEFAULT_INSTANT);
        return new Scenario(basecampId, leaderId, memberId, 0);
    }

    private Scenario saveRecruitingBasecampWithPendingApplication() {
        long leaderId = memberFixture.save().getId();
        long basecampId = saveBasecamp(leaderId, "RECRUITING", null);
        basecampFixture.insertMember(basecampId, leaderId, "LEADER", "ACTIVE", AT_DEFAULT_INSTANT);
        long memberId = saveVerifiedMember();
        basecampFixture.insertMember(basecampId, memberId, "MEMBER", "ACTIVE", AT_DEFAULT_INSTANT);
        basecampFixture.insertApplication(basecampId, memberId, "APPROVED", AT_DEFAULT_INSTANT);
        long applicationId =
                basecampFixture.insertApplication(basecampId, saveVerifiedMember(), "PENDING", AT_DEFAULT_INSTANT);
        return new Scenario(basecampId, leaderId, memberId, applicationId);
    }

    private long saveBasecamp(long leaderId, String status, String closedReason) {
        long spotId = spotFixture.insert(aSpot().name("개머리언덕"));
        return basecampFixture.insert(aBasecamp(leaderId, spotId)
                .capacity(3)
                .status(status)
                .closedReason(closedReason)
                .createdAt(AT_DEFAULT_INSTANT));
    }

    private long saveVerifiedMember() {
        long memberId = memberFixture.save().getId();
        identityVerificationFixture.verify(memberId, AT_DEFAULT_INSTANT);
        return memberId;
    }

    private int activeMemberCount(long basecampId) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM basecamp_member WHERE basecamp_id = ? AND status = 'ACTIVE'",
                Integer.class,
                basecampId);
    }

    private int eventCount(String eventType) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM outbox_event WHERE event_type = ?", Integer.class, eventType);
    }

    private List<Throwable> runConcurrently(List<Callable<Object>> actions) throws Exception {
        int threads = actions.size();
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<Object>> futures = new ArrayList<>();
            for (Callable<Object> action : actions) {
                Callable<Object> task = () -> {
                    ready.countDown();
                    start.await();
                    return action.call();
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

    private record Scenario(long basecampId, long leaderId, long memberId, long applicationId) {}
}
