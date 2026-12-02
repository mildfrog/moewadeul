package com.moewadeul.program.enrollment.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.LockWaits;
import com.moewadeul.common.testsupport.MemberRepositoryFixture;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.program.catalog.domain.ProgramErrorCode;
import com.moewadeul.program.catalog.domain.ProgramRepository;
import com.moewadeul.program.enrollment.domain.ExpiryTarget;
import com.moewadeul.program.enrollment.domain.ProgramApplicationRepository;
import com.moewadeul.program.enrollment.domain.ProgramVacancyAlertRepository;
import com.moewadeul.program.management.application.ProgramCatalogFixture;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.mysql.MySQLContainer;

@Tag("concurrency")
@IntegrationTest
class ProgramVacancyAlertConcurrencyIntegrationTest {

    private static final int CAPACITY = 1;

    @Autowired
    private ProgramVacancyAlertService vacancyAlertService;

    @Autowired
    private ProgramPaymentService paymentService;

    @Autowired
    private ProgramPaymentExpiryApplier expiryApplier;

    @Autowired
    private ProgramCatalogFixture catalog;

    @Autowired
    private MemberRepositoryFixture memberRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MySQLContainer mysql;

    private final CountDownLatch paused = new CountDownLatch(1);
    private final CountDownLatch resume = new CountDownLatch(1);
    private final AtomicBoolean pauseArmed = new AtomicBoolean();
    private ExecutorService executor;
    private ProgramApplyFixture fixture;
    private long programId;
    private long holderId;
    private long holderApplicationId;
    private long subscriberId;

    @BeforeEach
    void setUp() {
        executor = Executors.newFixedThreadPool(2);
        fixture = new ProgramApplyFixture(jdbc, memberRepository);
        programId = fixture.saveProgram(CAPACITY, false);
        holderId = fixture.saveMember();
        holderApplicationId = fixture.saveApplication(programId, holderId, "PENDING_PAYMENT");
        subscriberId = fixture.saveMember();
    }

    @AfterEach
    void tearDown() throws InterruptedException {
        PauseHooks.clear();
        resume.countDown();
        executor.shutdown();
        assertThat(executor.awaitTermination(60, TimeUnit.SECONDS)).isTrue();
    }

    @Test
    @DisplayName("[F-20][PG-07] 알림 신청이 정원이 찼다고 본 뒤 신청자가 취소해 커밋해도, 신청은 통보 없이 남지 않는다")
    void cancelCommitsAfterSubscriberSawFullProgram() throws Exception {
        pauseAfter(Set.of("ProgramApplicationRepository.countSeatHolders"));
        Future<Boolean> subscribe = executor.submit(() -> vacancyAlertService.subscribe(subscriberId, programId));
        awaitPaused();

        paymentService.cancel(holderId, holderApplicationId);
        resume.countDown();
        subscribeOutcome(subscribe);

        assertAlertNotStranded();
    }

    @Test
    @DisplayName("[F-20][PG-07] 취소가 행사 행을 잠근 채 알림 대상을 정하기 전에 알림 신청이 들어와도, 신청은 통보 없이 남지 않는다")
    void subscribeDuringCancelIsNotStranded() throws Exception {
        pauseAfter(Set.of("ProgramRepository.findByIdForUpdate"));
        Future<?> cancel = executor.submit(() -> paymentService.cancel(holderId, holderApplicationId));
        awaitPaused();

        Future<Boolean> subscribe = executor.submit(() -> vacancyAlertService.subscribe(subscriberId, programId));
        resume.countDown();
        cancel.get(60, TimeUnit.SECONDS);
        subscribeOutcome(subscribe);

        assertAlertNotStranded();
    }

    @Test
    @DisplayName("[F-20][PG-07] 취소가 알림 대상을 정한 뒤 들어온 알림 신청은 행사 행 공유 잠금으로 커밋을 기다렸다가 자리가 있다고 거절된다")
    void subscribeAfterAlertTargetsWaitsOnProgramLockUntilCancelCommits() throws Exception {
        pauseAfter(Set.of("ProgramVacancyAlertRepository.lockAlertTargets"));
        Future<?> cancel = executor.submit(() -> paymentService.cancel(holderId, holderApplicationId));
        awaitPaused();

        Future<Boolean> subscribe = executor.submit(() -> vacancyAlertService.subscribe(subscriberId, programId));
        LockWaits.await(mysql, 1, "알림 신청의 행사 행 공유 잠금");
        resume.countDown();
        cancel.get(60, TimeUnit.SECONDS);

        assertThatThrownBy(() -> subscribe.get(60, TimeUnit.SECONDS))
                .hasCauseInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e.getCause()).getErrorCode())
                        .isEqualTo(ProgramErrorCode.PROGRAM_SEATS_AVAILABLE));
        assertThat(fixture.vacancyAlertCount(programId, subscriberId)).isZero();
    }

    @Test
    @DisplayName("[F-20][PG-07] 알림 대상 잠금 읽기가 기본 키 순서로 훑어도, 행사 행을 기다리던 알림 신청과 교착 상태가 되지 않는다")
    void subscribeWaitingOnProgramDoesNotDeadlockAlertTargetScan() throws Exception {
        fixture.saveVacancyAlerts(programId, fixture.saveEmailVerifiedMembers(20));
        jdbc.execute("ANALYZE TABLE program_vacancy_alert");
        assertThat(jdbc.queryForList(
                        "EXPLAIN SELECT * FROM program_vacancy_alert WHERE program_id = ? ORDER BY id FOR UPDATE",
                        programId))
                .extracting(row -> row.get("key"))
                .as("알림 행이 모두 한 행사에 몰리면 옵티마이저가 기본 키 순서로 훑는다")
                .containsExactly("PRIMARY");
        pauseAfter(Set.of("ProgramRepository.findByIdForUpdate"));
        Future<?> cancel = executor.submit(() -> paymentService.cancel(holderId, holderApplicationId));
        awaitPaused();

        Future<Boolean> subscribe = executor.submit(() -> vacancyAlertService.subscribe(subscriberId, programId));
        LockWaits.await(mysql, 1, "알림 신청의 행사 행 공유 잠금");
        resume.countDown();
        cancel.get(60, TimeUnit.SECONDS);
        subscribeOutcome(subscribe);

        assertAlertNotStranded();
    }

    @Test
    @DisplayName("[F-20][PG-07] 만료로 자리가 난 행사의 알림 대상을 잠근 채 멈춰도, 바로 앞 행사의 알림 신청은 기다리지 않는다")
    void expiryAlertLockDoesNotBlockSubscribeOfNeighborProgram() throws Exception {
        long neighborProgramId = saveFullProgramWithAlerts();
        long releasedProgramId = fixture.saveProgram(CAPACITY, false);
        long expiringMember = fixture.saveMember();
        Instant now = MutableClock.DEFAULT_INSTANT;
        long applicationId =
                fixture.saveApplication(releasedProgramId, expiringMember, "PENDING_PAYMENT", now.minusSeconds(60));
        fixture.saveVacancyAlerts(releasedProgramId, fixture.saveEmailVerifiedMembers(3));
        long newSubscriber = fixture.saveMember();
        pauseAfter(Set.of("ProgramVacancyAlertRepository.lockAlertTargets"));

        Future<Boolean> expire = executor.submit(
                () -> expiryApplier.expire(new ExpiryTarget(applicationId, expiringMember, releasedProgramId), now));
        awaitPaused();

        Future<Boolean> subscribe =
                executor.submit(() -> vacancyAlertService.subscribe(newSubscriber, neighborProgramId));
        assertThat(subscribe).succeedsWithin(Duration.ofSeconds(3)).isEqualTo(true);
        resume.countDown();
        assertThat(expire.get(60, TimeUnit.SECONDS)).isTrue();
    }

    @Test
    @DisplayName("[F-17][PG-07] 정원을 늘려 자리가 난 행사의 알림 대상을 잠근 채 멈춰도, 바로 앞 행사의 알림 신청은 기다리지 않는다")
    void capacityIncreaseAlertLockDoesNotBlockSubscribeOfNeighborProgram() throws Exception {
        long neighborProgramId = saveFullProgramWithAlerts();
        long releasedProgramId = fixture.saveProgram(CAPACITY, false);
        fixture.fillSeats(releasedProgramId, CAPACITY);
        fixture.saveVacancyAlerts(releasedProgramId, fixture.saveEmailVerifiedMembers(3));
        long adminId = fixture.saveMember();
        long newSubscriber = fixture.saveMember();
        pauseAfter(Set.of("ProgramVacancyAlertRepository.lockAlertTargets"));

        Future<?> revise = executor.submit(() -> catalog.reviseCapacity(adminId, releasedProgramId, CAPACITY + 1));
        awaitPaused();

        Future<Boolean> subscribe =
                executor.submit(() -> vacancyAlertService.subscribe(newSubscriber, neighborProgramId));
        assertThat(subscribe).succeedsWithin(Duration.ofSeconds(3)).isEqualTo(true);
        resume.countDown();
        revise.get(60, TimeUnit.SECONDS);
    }

    // 이 다음에 만드는 행사의 알림 행은 유니크 인덱스에서 이 행사의 알림 행 바로 뒤에 놓인다.
    private long saveFullProgramWithAlerts() {
        long neighborProgramId = fixture.saveProgram(CAPACITY, false);
        fixture.fillSeats(neighborProgramId, CAPACITY);
        fixture.saveVacancyAlerts(neighborProgramId, fixture.saveEmailVerifiedMembers(3));
        return neighborProgramId;
    }

    private void assertAlertNotStranded() {
        int alerts = fixture.vacancyAlertCount(programId, subscriberId);
        LocalDateTime notifiedAt = alerts == 1 ? fixture.vacancyAlertNotifiedAt(programId, subscriberId) : null;
        int freeSeats = CAPACITY - fixture.activeCount(programId);

        assertThat(alerts == 1 && notifiedAt == null && freeSeats > 0)
                .as("빈자리 %d개인데 알림 신청 %d건이 알린 적 없이 남았다", freeSeats, alerts)
                .isFalse();
    }

    private void subscribeOutcome(Future<Boolean> subscribe) throws Exception {
        try {
            subscribe.get(60, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            assertThat(e.getCause()).isInstanceOf(BusinessException.class);
            assertThat(((BusinessException) e.getCause()).getErrorCode())
                    .isEqualTo(ProgramErrorCode.PROGRAM_SEATS_AVAILABLE);
        }
    }

    private void pauseAfter(Set<String> calls) {
        pauseArmed.set(true);
        PauseHooks.afterCalls = calls;
        PauseHooks.action = this::pauseOnce;
    }

    private void pauseOnce() {
        if (!pauseArmed.compareAndSet(true, false)) {
            return;
        }
        paused.countDown();
        try {
            assertThat(resume.await(60, TimeUnit.SECONDS)).isTrue();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    private void awaitPaused() throws InterruptedException {
        assertThat(paused.await(10, TimeUnit.SECONDS)).isTrue();
    }

    static final class PauseHooks {

        static volatile Set<String> afterCalls = Set.of();
        static volatile Runnable action;

        private PauseHooks() {}

        static void clear() {
            afterCalls = Set.of();
            action = null;
        }

        private static void after(String call) {
            Runnable hook = action;
            if (hook != null && afterCalls.contains(call)) {
                hook.run();
            }
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class PauseHookConfig {

        @Bean
        static BeanPostProcessor programPauseHookPostProcessor() {
            return new BeanPostProcessor() {
                @Override
                public Object postProcessAfterInitialization(Object bean, String beanName) {
                    if (bean instanceof ProgramApplicationRepository) {
                        return wrap(bean, ProgramApplicationRepository.class);
                    }
                    if (bean instanceof ProgramRepository) {
                        return wrap(bean, ProgramRepository.class);
                    }
                    if (bean instanceof ProgramVacancyAlertRepository) {
                        return wrap(bean, ProgramVacancyAlertRepository.class);
                    }
                    return bean;
                }
            };
        }

        private static Object wrap(Object target, Class<?> port) {
            return Proxy.newProxyInstance(
                    target.getClass().getClassLoader(), new Class<?>[] {port}, (proxy, method, args) -> {
                        Object result;
                        try {
                            result = method.invoke(target, args);
                        } catch (InvocationTargetException e) {
                            throw e.getCause();
                        }
                        PauseHooks.after(port.getSimpleName() + "." + method.getName());
                        return result;
                    });
        }
    }
}
