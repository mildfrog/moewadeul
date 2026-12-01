package com.moewadeul.member.signup.application;

import static com.moewadeul.common.testsupport.OutboxEventRowFixture.anOutboxEvent;
import static com.moewadeul.member.account.domain.MemberBuilder.aMember;
import static org.assertj.core.api.Assertions.assertThat;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.RateLimitedException;
import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MemberRepositoryFixture;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.common.testsupport.OutboxEventRowFixture;
import com.moewadeul.common.testsupport.TestSequence;
import com.moewadeul.member.account.domain.MemberErrorCode;
import com.moewadeul.member.account.domain.Nickname;
import com.moewadeul.member.verification.application.EmailVerificationFixture;
import com.moewadeul.member.verification.domain.EmailVerificationEvents;
import java.sql.Timestamp;
import java.time.Duration;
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
import java.util.function.IntFunction;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@Tag("concurrency")
@IntegrationTest
class MemberSignupConcurrencyIntegrationTest {

    private static final int THREADS = 10;
    private static final String VALID_PASSWORD = "Passw0rd!xyz";
    private static final String REQUEST_IP = "203.0.113.7";
    private static final int IP_HOURLY_LIMIT = 20;

    @Autowired
    MemberSignupService memberSignupService;

    @Autowired
    MemberRepositoryFixture memberJpaRepository;

    @Autowired
    EmailVerificationFixture emailVerificationFixture;

    @Autowired
    MutableClock clock;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    OutboxEventRowFixture outboxFixture;

    @RepeatedTest(5)
    @DisplayName("[F-01][EV-06] 같은 이메일로 동시에 가입하면 1건만 성공하고 나머지는 MEMBER_EMAIL_DUPLICATED")
    void onlyOneSignupSucceedsForSameEmail() throws Exception {
        // given
        String email = TestSequence.email();

        // when
        List<Throwable> failures = signUpConcurrently(
                THREADS, i -> new SignupCommand(email, VALID_PASSWORD, TestSequence.nickname(), REQUEST_IP));

        // then
        assertOnlyDuplicateFailures(failures, MemberErrorCode.MEMBER_EMAIL_DUPLICATED);
        assertThat(memberJpaRepository.count()).isEqualTo(1);
        assertThat(memberJpaRepository.existsByEmail(email)).isTrue();
    }

    @RepeatedTest(5)
    @DisplayName("[F-01] 같은 닉네임으로 동시에 가입하면 1건만 성공하고 나머지는 MEMBER_NICKNAME_DUPLICATED")
    void onlyOneSignupSucceedsForSameNickname() throws Exception {
        // given
        String nickname = TestSequence.nickname();

        // when
        List<Throwable> failures = signUpConcurrently(
                THREADS, i -> new SignupCommand(TestSequence.email(), VALID_PASSWORD, nickname, REQUEST_IP));

        // then
        assertOnlyDuplicateFailures(failures, MemberErrorCode.MEMBER_NICKNAME_DUPLICATED);
        assertThat(memberJpaRepository.count()).isEqualTo(1);
        assertThat(memberJpaRepository.existsByNickname(new Nickname(nickname))).isTrue();
    }

    @RepeatedTest(5)
    @DisplayName("[F-01][EV-03] 한 시간에 인증 메일을 19건 요청한 IP에서 가입 10건이 동시에 오면 1건만 성공하고 나머지는 SIGNUP_LIMITED다")
    void onlyOneSignupSucceedsWhenIpIsOneBelowHourlyLimit() throws Exception {
        // given
        insertQueuedSends(REQUEST_IP, IP_HOURLY_LIMIT - 1);

        // when
        List<Throwable> failures = signUpConcurrently(THREADS, i -> signupFrom(REQUEST_IP));

        // then
        assertOnlyLimitedFailures(failures, THREADS - 1);
        assertThat(sendsInHour(REQUEST_IP)).isEqualTo(IP_HOURLY_LIMIT);
    }

    @RepeatedTest(3)
    @DisplayName("[F-01][EV-03] 처음 보는 IP에서 가입 30건이 동시에 오면 한 시간 한도인 20건만 성공하고 나머지는 SIGNUP_LIMITED다")
    void signupsFromOneIpNeverExceedHourlyLimit() throws Exception {
        // given
        int requests = 30;

        // when
        List<Throwable> failures = signUpConcurrently(requests, i -> signupFrom(REQUEST_IP));

        // then
        assertOnlyLimitedFailures(failures, requests - IP_HOURLY_LIMIT);
        assertThat(sendsInHour(REQUEST_IP)).isEqualTo(IP_HOURLY_LIMIT);
    }

    @RepeatedTest(5)
    @DisplayName("[F-01][EV-03] 한 시간에 인증 메일을 19건 요청한 IP에서 가입 5건과 다른 회원의 재발송 5건이 동시에 오면 1건만 성공하고 그 IP의 발송은 20건이다")
    void signupsAndResendsFromOneIpShareHourlyLimit() throws Exception {
        // given
        insertQueuedSends(REQUEST_IP, IP_HOURLY_LIMIT - 1);
        List<Callable<?>> requests = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            SignupCommand command = signupFrom(REQUEST_IP);
            requests.add(() -> memberSignupService.signUp(command));
        }
        for (int i = 0; i < 5; i++) {
            long memberId = memberJpaRepository.saveAndFlush(aMember().build()).getId();
            requests.add(() -> {
                emailVerificationFixture.requestResend(memberId, REQUEST_IP);
                return null;
            });
        }

        // when
        List<Throwable> failures = runConcurrently(requests);

        // then
        assertThat(failures)
                .hasSize(requests.size() - 1)
                .allSatisfy(failure -> assertThat(failure)
                        .isInstanceOfSatisfying(
                                RateLimitedException.class,
                                e -> assertThat(e.getErrorCode())
                                        .isIn(MemberErrorCode.SIGNUP_LIMITED, MemberErrorCode.EMAIL_RESEND_LIMITED)));
        assertThat(sendsInHour(REQUEST_IP)).isEqualTo(IP_HOURLY_LIMIT);
    }

    private static SignupCommand signupFrom(String requestIp) {
        return new SignupCommand(TestSequence.email(), VALID_PASSWORD, TestSequence.nickname(), requestIp);
    }

    private static void assertOnlyLimitedFailures(List<Throwable> failures, int expectedCount) {
        assertThat(failures)
                .hasSize(expectedCount)
                .allSatisfy(failure -> assertThat(failure)
                        .isInstanceOfSatisfying(
                                RateLimitedException.class,
                                e -> assertThat(e.getErrorCode()).isEqualTo(MemberErrorCode.SIGNUP_LIMITED)));
    }

    private void insertQueuedSends(String requestIp, int count) {
        Instant now = clock.instant();
        Instant nextAttempt = now.plus(Duration.ofDays(1));
        for (int i = 0; i < count; i++) {
            long memberId = memberJpaRepository.saveAndFlush(aMember().build()).getId();
            outboxFixture.insert(anOutboxEvent()
                    .eventType(EmailVerificationEvents.EVENT_TYPE)
                    .aggregateType(EmailVerificationEvents.AGGREGATE_TYPE)
                    .aggregateId(memberId)
                    .payload("{\"requestIp\": \"" + requestIp + "\"}")
                    .attemptCount(3)
                    .lockedUntil(nextAttempt)
                    .createdAt(now));
        }
    }

    private int sendsInHour(String requestIp) {
        Timestamp since = Timestamp.from(clock.instant().minus(Duration.ofHours(1)));
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM outbox_event WHERE event_type = ? AND created_at > ?"
                        + " AND JSON_UNQUOTE(JSON_EXTRACT(payload, '$.requestIp')) = ?",
                Integer.class,
                EmailVerificationEvents.EVENT_TYPE,
                since,
                requestIp);
    }

    private void assertOnlyDuplicateFailures(List<Throwable> failures, MemberErrorCode expected) {
        assertThat(failures)
                .hasSize(THREADS - 1)
                .allSatisfy(failure -> assertThat(failure)
                        .isInstanceOfSatisfying(
                                BusinessException.class,
                                e -> assertThat(e.getErrorCode()).isEqualTo(expected)));
    }

    private List<Throwable> signUpConcurrently(int threads, IntFunction<SignupCommand> commandFactory)
            throws Exception {
        List<Callable<?>> requests = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            SignupCommand command = commandFactory.apply(i);
            requests.add(() -> memberSignupService.signUp(command));
        }
        return runConcurrently(requests);
    }

    private static List<Throwable> runConcurrently(List<Callable<?>> requests) throws Exception {
        int threads = requests.size();
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (Callable<?> request : requests) {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    return request.call();
                }));
            }
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            return collectFailures(futures);
        } finally {
            executor.shutdown();
            assertThat(executor.awaitTermination(30, TimeUnit.SECONDS)).isTrue();
        }
    }

    private static List<Throwable> collectFailures(List<Future<?>> futures) throws InterruptedException {
        List<Throwable> failures = new ArrayList<>();
        for (Future<?> future : futures) {
            try {
                future.get(30, TimeUnit.SECONDS);
            } catch (ExecutionException e) {
                failures.add(e.getCause());
            } catch (java.util.concurrent.TimeoutException e) {
                failures.add(e);
            }
        }
        return failures;
    }
}
