package com.moewadeul.member.signup.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.moewadeul.common.error.RateLimitedException;
import com.moewadeul.member.account.application.MemberMetrics;
import com.moewadeul.member.account.domain.Member;
import com.moewadeul.member.account.domain.MemberRepository;
import com.moewadeul.member.signup.domain.AdminDisposableEmailDomainRepository;
import com.moewadeul.member.signup.domain.DisposableEmailDomainRepository;
import com.moewadeul.member.verification.application.EmailSendIpLimiter;
import com.moewadeul.member.verification.domain.EmailVerificationPolicy;
import com.moewadeul.member.verification.domain.SendWindow;
import com.moewadeul.outbox.event.application.OutboxEventRecorder;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

class MemberSignupServiceTest {

    private static final int REQUESTS = 8;

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
    private static final SendWindow NO_SENDS = new SendWindow(0, null);
    private static final SendWindow IP_LIMIT_FILLED = new SendWindow(EmailVerificationPolicy.IP_LIMIT, NOW);

    private final MemberRepository memberRepository = mock(MemberRepository.class);
    private final EmailSendIpLimiter limiter = mock(EmailSendIpLimiter.class);
    private final TransactionTemplate transaction = mock(TransactionTemplate.class);
    private final AtomicInteger hashing = new AtomicInteger();
    private final AtomicInteger maxHashing = new AtomicInteger();
    private final AtomicInteger hashes = new AtomicInteger();
    private final PasswordEncoder slowEncoder = mock(PasswordEncoder.class);
    private final ExecutorService executor = Executors.newFixedThreadPool(REQUESTS);
    private final MemberSignupService service = new MemberSignupService(
            memberRepository,
            mock(DisposableEmailDomainRepository.class),
            mock(AdminDisposableEmailDomainRepository.class),
            mock(OutboxEventRecorder.class),
            mock(MemberMetrics.class),
            limiter,
            slowEncoder,
            transaction,
            Clock.fixed(NOW, ZoneOffset.UTC));

    MemberSignupServiceTest() {
        when(transaction.execute(any()))
                .thenAnswer(invocation ->
                        invocation.<TransactionCallback<?>>getArgument(0).doInTransaction(null));
        when(limiter.peekSendsByIp(anyString())).thenReturn(NO_SENDS);
        when(limiter.lockSendsByIp(anyString())).thenReturn(NO_SENDS);
        when(memberRepository.save(any())).thenAnswer(invocation -> withId(invocation.getArgument(0)));
        when(slowEncoder.encode(anyString())).thenAnswer(invocation -> {
            maxHashing.accumulateAndGet(hashing.incrementAndGet(), Math::max);
            hashes.incrementAndGet();
            Thread.sleep(50);
            hashing.decrementAndGet();
            return "hash";
        });
    }

    @AfterEach
    void shutdown() {
        executor.shutdownNow();
    }

    @Test
    @DisplayName("[F-01] 가입이 한꺼번에 몰려도 BCrypt는 한 번에 둘까지만 계산한다")
    void hashesAtMostTwoAtOnce() throws Exception {
        List<Throwable> failures = signUpTogether();

        assertThat(failures).isEmpty();
        assertThat(hashes.get()).isEqualTo(REQUESTS);
        assertThat(maxHashing.get()).isEqualTo(MemberSignupService.MAX_CONCURRENT_SIGNUPS);
    }

    @Test
    @DisplayName("[F-01][EV-03] 줄 서 있던 가입은 차례가 온 뒤 IP 한도를 보므로, 그사이 한도가 차면 해시를 계산하지 않고 SIGNUP_LIMITED다")
    void waitingSignupsSeeLimitFilledWhileQueued() throws Exception {
        AtomicInteger committed = new AtomicInteger();
        CountDownLatch permitHoldersCommitted = new CountDownLatch(MemberSignupService.MAX_CONCURRENT_SIGNUPS);
        doAnswer(invocation -> {
                    committed.incrementAndGet();
                    permitHoldersCommitted.countDown();
                    assertThat(permitHoldersCommitted.await(5, TimeUnit.SECONDS))
                            .isTrue();
                    return withId(invocation.getArgument(0));
                })
                .when(memberRepository)
                .save(any());
        doAnswer(invocation ->
                        committed.get() >= MemberSignupService.MAX_CONCURRENT_SIGNUPS ? IP_LIMIT_FILLED : NO_SENDS)
                .when(limiter)
                .peekSendsByIp(anyString());

        List<Throwable> failures = signUpTogether();

        assertThat(hashes.get()).isEqualTo(MemberSignupService.MAX_CONCURRENT_SIGNUPS);
        assertThat(failures)
                .hasSize(REQUESTS - MemberSignupService.MAX_CONCURRENT_SIGNUPS)
                .allSatisfy(failure -> assertThat(failure).isInstanceOf(RateLimitedException.class));
    }

    private static Member withId(Member member) {
        ReflectionTestUtils.setField(member, "id", 1L);
        return member;
    }

    private List<Throwable> signUpTogether() throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < REQUESTS; i++) {
            SignupCommand command =
                    new SignupCommand("user" + i + "@example.com", "Passw0rd!xyz", "nick" + i, "203.0.113.7");
            futures.add(executor.submit(() -> {
                start.await();
                return service.signUp(command);
            }));
        }
        start.countDown();
        List<Throwable> failures = new ArrayList<>();
        for (Future<?> future : futures) {
            try {
                future.get(10, TimeUnit.SECONDS);
            } catch (java.util.concurrent.ExecutionException e) {
                failures.add(e.getCause());
            }
        }
        return failures;
    }
}
