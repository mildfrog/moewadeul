package com.moewadeul.outbox.relay.application;

import static com.moewadeul.common.testsupport.OutboxEventRowFixture.anOutboxEvent;
import static com.moewadeul.outbox.relay.application.OutboxFixture.subscriptionsOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.moewadeul.common.scheduling.ShutdownSignal;
import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.common.testsupport.OutboxEventRowFixture;
import com.moewadeul.notification.event.application.OtherModuleOutboxEventHandler;
import com.moewadeul.outbox.event.application.OutboxEventRecorder;
import com.moewadeul.outbox.event.application.OutboxSubscriptions;
import com.moewadeul.outbox.event.domain.OutboxEventHandler;
import com.moewadeul.outbox.event.domain.OutboxEventRepository;
import com.moewadeul.outbox.event.domain.OutboxLane;
import com.moewadeul.outbox.event.domain.OutboxMessage;
import com.moewadeul.outbox.relay.domain.OutboxProperties;
import com.moewadeul.outbox.relay.infrastructure.OutboxEventMapper;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

@Tag("concurrency")
@IntegrationTest
class OutboxReliabilityIntegrationTest {

    private static final String AGGREGATE_TYPE = "TEST_AGGREGATE";
    private static final String UNKNOWN_EVENT_TYPE = "UNKNOWN_EVENT";
    private static final String SHARED_EVENT_TYPE = "TEST_SHARED_EVENT";
    private static final int CONCURRENT_EVENT_COUNT = 20;
    private static final int CONCURRENT_PUBLISHER_COUNT = 2;
    private static final long THREAD_TIMEOUT_SECONDS = 30;

    @Autowired
    private OutboxPublisher publisher;

    @Autowired
    private OutboxEventStore store;

    @Autowired
    private OutboxEventRecorder recorder;

    @Autowired
    private OutboxEventMapper eventMapper;

    @Autowired
    private OutboxProperties properties;

    @Autowired
    private RecordingOutboxEventHandler handler;

    @Autowired
    private OutboxEventRepository repository;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private OutboxEventRowFixture outboxFixture;

    @Autowired
    private MutableClock clock;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void resetHandler() {
        handler.reset();
    }

    @Test
    @DisplayName("[NFR-04] 원래 작업의 트랜잭션이 롤백되면 outbox_event 행이 남지 않고 처리기도 호출되지 않는다")
    void rolledBackTransactionLeavesNoEventAndNeverCallsHandler() {
        // when
        assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(status -> {
                    recorder.record(RecordingOutboxEventHandler.EVENT_TYPE, AGGREGATE_TYPE, 1L, Map.of("sequence", 1));
                    throw new IllegalStateException("원래 작업 실패");
                }))
                .isInstanceOf(IllegalStateException.class);
        int processed = publisher.publishPending(OutboxLane.DEFAULT);

        // then
        assertThat(countEvents()).isZero();
        assertThat(processed).isZero();
        assertThat(handler.callCount()).isZero();
    }

    @Test
    @DisplayName("[NFR-04] 처리기가 예외를 던지면 이벤트는 PENDING으로 남고, 재시도 간격이 지난 뒤 다음 발행에서 처리돼 PUBLISHED가 된다")
    void eventStaysPendingWhenHandlerFailsAndIsPublishedAfterRetryDelay() {
        // given
        long eventId = recordEvents(1, RecordingOutboxEventHandler.EVENT_TYPE).get(0);
        handler.failNextCalls(1);

        // when
        int firstRun = publisher.publishPending(OutboxLane.DEFAULT);

        // then
        assertThat(firstRun).isEqualTo(1);
        Map<String, Object> afterFailure = findEvent(eventId);
        assertThat(afterFailure.get("status")).isEqualTo("PENDING");
        assertThat(afterFailure.get("attempt_count")).isEqualTo(1);
        assertThat(afterFailure.get("last_error"))
                .isEqualTo("IllegalStateException: " + RecordingOutboxEventHandler.FAILURE_MESSAGE);

        // when
        int beforeRetryDelay = publisher.publishPending(OutboxLane.DEFAULT);

        // then
        assertThat(beforeRetryDelay).isZero();
        assertThat(handler.callCount()).isEqualTo(1);

        // when
        clock.advance(properties.retryDelay());
        int afterRetryDelay = publisher.publishPending(OutboxLane.DEFAULT);

        // then
        assertThat(afterRetryDelay).isEqualTo(1);
        Map<String, Object> afterRetry = findEvent(eventId);
        assertThat(afterRetry.get("status")).isEqualTo("PUBLISHED");
        assertThat(afterRetry.get("published_at")).isNotNull();
        assertThat(handler.calledEventIds()).containsExactly(eventId, eventId);
    }

    @Test
    @DisplayName("[NFR-04] 재시도 한도(maxAttempts)만큼 실패하면 이벤트는 FAILED가 되고 더 이상 처리되지 않는다")
    void eventBecomesFailedWhenAttemptsReachMaxAttempts() {
        // given
        int maxAttempts = properties.maxAttempts();
        long eventId = recordEvents(1, RecordingOutboxEventHandler.EVENT_TYPE).get(0);
        handler.failNextCalls(maxAttempts);

        // when
        for (int attempt = 1; attempt < maxAttempts; attempt++) {
            publisher.publishPending(OutboxLane.DEFAULT);
            clock.advance(properties.retryMaxDelay());
        }

        // then
        assertThat(findEvent(eventId).get("status")).isEqualTo("PENDING");

        // when
        publisher.publishPending(OutboxLane.DEFAULT);
        clock.advance(properties.retryMaxDelay());
        int afterLimit = publisher.publishPending(OutboxLane.DEFAULT);

        // then
        Map<String, Object> failed = findEvent(eventId);
        assertThat(failed.get("status")).isEqualTo("FAILED");
        assertThat(failed.get("attempt_count")).isEqualTo(maxAttempts);
        assertThat(failed.get("locked_until")).isNull();
        assertThat(afterLimit).isZero();
        assertThat(handler.callCount()).isEqualTo(maxAttempts);
    }

    @Test
    @DisplayName("[NFR-04] 실패할 때마다 다음 재시도까지의 간격이 두 배로 늘고 상한에서 멈춘다")
    void retryDelayDoublesOnEachFailureUpToMaxDelay() {
        // given
        int failures = properties.maxAttempts() - 1;
        long eventId = recordEvents(1, RecordingOutboxEventHandler.EVENT_TYPE).get(0);
        handler.failNextCalls(failures);
        List<Duration> delays = new ArrayList<>();

        // when
        for (int attempt = 0; attempt < failures; attempt++) {
            publisher.publishPending(OutboxLane.DEFAULT);
            Duration delay = Duration.between(clock.instant(), lockedUntil(eventId));
            delays.add(delay);
            clock.advance(delay);
        }

        // then
        assertThat(delays).isEqualTo(expectedDelays(failures));
        assertThat(delays).contains(properties.retryMaxDelay());
        assertThat(findEvent(eventId).get("status")).isEqualTo("PENDING");
    }

    @Test
    @DisplayName("[NFR-04] 메일 서버에 연결하지 못한 일시적인 실패는 한도를 넘어도 FAILED로 두지 않고, 서버가 돌아오면 PUBLISHED가 된다")
    void transientMailFailureIsRetriedBeyondMaxAttemptsUntilItSucceeds() {
        // given
        int failures = properties.maxAttempts() + 2;
        long eventId = recordEvents(1, RecordingOutboxEventHandler.EVENT_TYPE).get(0);
        handler.failNextCallsTransiently(failures);

        // when
        for (int attempt = 0; attempt < failures; attempt++) {
            publisher.publishPending(OutboxLane.DEFAULT);
            clock.advance(properties.retryMaxDelay());
        }

        // then
        Map<String, Object> afterOutage = findEvent(eventId);
        assertThat(afterOutage.get("status")).isEqualTo("PENDING");
        assertThat(afterOutage.get("attempt_count")).isEqualTo(failures);

        // when
        int afterRecovery = publisher.publishPending(OutboxLane.DEFAULT);

        // then
        assertThat(afterRecovery).isEqualTo(1);
        assertThat(findEvent(eventId).get("status")).isEqualTo("PUBLISHED");
        assertThat(handler.callCount()).isEqualTo(failures + 1);
    }

    @Test
    @DisplayName("[NFR-04] 일시적인 실패도 이벤트를 만든 지 일시 실패 재시도 기간(26시간)이 지났으면 FAILED로 굳히고, 기간 안의 이벤트는 PENDING으로 둔다")
    void transientFailureBecomesFailedOnlyAfterRetryWindow() {
        // given
        long older = recordEvents(1, RecordingOutboxEventHandler.EVENT_TYPE).get(0);
        clock.advance(Duration.ofSeconds(1));
        long younger = recordEvents(1, RecordingOutboxEventHandler.EVENT_TYPE).get(1);
        clock.advance(properties.transientRetryWindow().minusSeconds(1));
        handler.failNextCallsTransiently(2);

        // when
        int processed = publisher.publishPending(OutboxLane.DEFAULT);

        // then
        assertThat(processed).isEqualTo(2);
        Map<String, Object> expired = findEvent(older);
        assertThat(expired.get("status")).isEqualTo("FAILED");
        assertThat(expired.get("locked_until")).isNull();
        Map<String, Object> retrying = findEvent(younger);
        assertThat(retrying.get("status")).isEqualTo("PENDING");
        assertThat(retrying.get("locked_until")).isNotNull();
    }

    @Test
    @DisplayName("[NFR-04] 행의 이벤트 종류와 구독 모듈에 맞는 처리기가 없으면 시도 횟수를 올리고 오류를 기록한다")
    void missingHandlerIsRecordedAsFailedAttempt() {
        // given
        long eventId = outboxFixture.insert(anOutboxEvent().eventType(UNKNOWN_EVENT_TYPE));

        // when
        int processed = publisher.publishPending(OutboxLane.DEFAULT);

        // then
        assertThat(processed).isEqualTo(1);
        Map<String, Object> event = findEvent(eventId);
        assertThat(event.get("status")).isEqualTo("PENDING");
        assertThat(event.get("attempt_count")).isEqualTo(1);
        assertThat(event.get("last_error")).isEqualTo("no handler for " + UNKNOWN_EVENT_TYPE + "/outbox");
        assertThat(handler.callCount()).isZero();
    }

    @Test
    @DisplayName("[NFR-04] 사건을 구독한 처리기마다 행이 따로라서, 한 처리기만 실패하면 그 행만 재시도되고 성공한 처리기는 다시 불리지 않는다")
    void eachSubscriberRetriesIndependently() {
        // given
        OtherModuleOutboxEventHandler otherModule =
                new OtherModuleOutboxEventHandler(SHARED_EVENT_TYPE, OutboxLane.DEFAULT);
        List<Long> outboxCalls = new ArrayList<>();
        OutboxEventHandler outboxModule = new OutboxEventHandler() {
            @Override
            public Set<String> eventTypes() {
                return Set.of(SHARED_EVENT_TYPE);
            }

            @Override
            public void handle(OutboxMessage message) {
                outboxCalls.add(message.eventId());
            }
        };
        OutboxSubscriptions subscriptions = subscriptionsOf(otherModule, outboxModule);
        transactionTemplate.executeWithoutResult(
                status -> new OutboxEventRecorder(repository, subscriptions, jsonMapper, clock)
                        .record(SHARED_EVENT_TYPE, AGGREGATE_TYPE, 1L, Map.of("sequence", 1)));
        long otherRow = rowOf(OtherModuleOutboxEventHandler.SUBSCRIBER);
        long outboxRow = rowOf("outbox");
        otherModule.failNextCalls(1);
        OutboxPublisher sharedPublisher = new OutboxPublisher(store, clock, subscriptions, new ShutdownSignal());

        // when
        int firstRun = sharedPublisher.publishPending(OutboxLane.DEFAULT);

        // then
        assertThat(firstRun).isEqualTo(2);
        assertThat(findEvent(outboxRow).get("status")).isEqualTo("PUBLISHED");
        Map<String, Object> failed = findEvent(otherRow);
        assertThat(failed.get("status")).isEqualTo("PENDING");
        assertThat(failed.get("attempt_count")).isEqualTo(1);
        assertThat(failed.get("last_error"))
                .isEqualTo("IllegalStateException: " + OtherModuleOutboxEventHandler.FAILURE_MESSAGE);

        // when
        clock.advance(properties.retryDelay());
        int retryRun = sharedPublisher.publishPending(OutboxLane.DEFAULT);

        // then
        assertThat(retryRun).isEqualTo(1);
        assertThat(findEvent(otherRow).get("status")).isEqualTo("PUBLISHED");
        assertThat(otherModule.calledEventIds()).containsExactly(otherRow, otherRow);
        assertThat(outboxCalls).containsExactly(outboxRow);
    }

    @RepeatedTest(5)
    @DisplayName("[NFR-04] 발행기 두 개가 동시에 발행해도 이벤트마다 처리기는 한 번만 호출된다")
    void eachEventIsHandledOnceWhenTwoPublishersRunConcurrently() throws Exception {
        // given
        List<Long> eventIds = recordEvents(CONCURRENT_EVENT_COUNT, RecordingOutboxEventHandler.EVENT_TYPE);
        ExecutorService executor = Executors.newFixedThreadPool(CONCURRENT_PUBLISHER_COUNT);
        CountDownLatch ready = new CountDownLatch(CONCURRENT_PUBLISHER_COUNT);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();

        // when
        try {
            for (int i = 0; i < CONCURRENT_PUBLISHER_COUNT; i++) {
                results.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    return publisher.publishPending(OutboxLane.DEFAULT);
                }));
            }
            ready.await(THREAD_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            start.countDown();
            int processed = 0;
            for (Future<Integer> result : results) {
                processed += result.get(THREAD_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            }

            // then
            assertThat(processed).isEqualTo(CONCURRENT_EVENT_COUNT);
        } finally {
            executor.shutdownNow();
        }
        assertThat(handler.calledEventIds()).containsExactlyInAnyOrderElementsOf(eventIds);
        assertThat(countEventsByStatus("PUBLISHED")).isEqualTo(CONCURRENT_EVENT_COUNT);
        assertThat(sumAttemptCount()).isZero();
    }

    @Test
    @DisplayName("[NFR-04] 임대가 끝나지 않은 이벤트는 다른 발행기가 집지 않고, 임대 시간이 지나면 다시 집는다")
    void leasedEventIsClaimedAgainOnlyAfterLeaseExpires() {
        // given
        long eventId = recordEvents(1, RecordingOutboxEventHandler.EVENT_TYPE).get(0);
        assertThat(store.claim(clock.instant(), OutboxLane.DEFAULT).deliveries())
                .hasSize(1);

        // when
        clock.advance(properties.lease().minusSeconds(1));
        int beforeExpiry = publisher.publishPending(OutboxLane.DEFAULT);

        // then
        assertThat(beforeExpiry).isZero();
        assertThat(handler.callCount()).isZero();

        // when
        clock.advance(Duration.ofSeconds(1));
        int afterExpiry = publisher.publishPending(OutboxLane.DEFAULT);

        // then
        assertThat(afterExpiry).isEqualTo(1);
        assertThat(handler.calledEventIds()).containsExactly(eventId);
        assertThat(findEvent(eventId).get("status")).isEqualTo("PUBLISHED");
    }

    @Test
    @DisplayName("[NFR-04] 앱이 죽어 임대만 남은 이벤트는 다시 뜰 때 풀려 바로 처리하고, 실패해 재시도를 기다리는 이벤트의 간격은 그대로 둔다")
    void restartReleasesLeasesOfDeadRunButKeepsRetryDelay() {
        // given
        long waitingRetry =
                recordEvents(1, RecordingOutboxEventHandler.EVENT_TYPE).get(0);
        handler.failNextCalls(1);
        publisher.publishPending(OutboxLane.DEFAULT);
        long leasedByDeadRun =
                recordEvents(1, RecordingOutboxEventHandler.EVENT_TYPE).getLast();
        assertThat(store.claim(clock.instant(), OutboxLane.DEFAULT).deliveries())
                .extracting(delivery -> delivery.message().eventId())
                .containsExactly(leasedByDeadRun);

        // when
        publisher.releaseLeasesOfPreviousRun();
        publisher.publishPending(OutboxLane.DEFAULT);

        // then
        assertThat(findEvent(leasedByDeadRun).get("status")).isEqualTo("PUBLISHED");
        assertThat(findEvent(waitingRetry).get("status")).isEqualTo("PENDING");
    }

    @Test
    @DisplayName("[NFR-04] 앱이 종료를 시작하면 발행기는 처리하던 이벤트 하나만 마치고 멈추고, 처리하지 않은 이벤트는 임대를 풀어 다음 발행기가 바로 집는다")
    void stopsAfterCurrentEventOnShutdownAndReleasesLeaseOfUnprocessedEvents() {
        // given
        List<Long> eventIds = recordEvents(3, RecordingOutboxEventHandler.EVENT_TYPE);
        ShutdownSignal signal = new ShutdownSignal();
        List<Long> handledByStoppingPublisher = new ArrayList<>();
        OutboxEventHandler shutdownStartingHandler = new OutboxEventHandler() {
            @Override
            public Set<String> eventTypes() {
                return Set.of(RecordingOutboxEventHandler.EVENT_TYPE);
            }

            @Override
            public void handle(OutboxMessage message) {
                handledByStoppingPublisher.add(message.eventId());
                signal.request();
            }
        };
        OutboxPublisher stoppingPublisher =
                new OutboxPublisher(store, clock, subscriptionsOf(shutdownStartingHandler), signal);

        // when
        int processed = stoppingPublisher.publishPending(OutboxLane.DEFAULT);

        // then
        assertThat(processed).isEqualTo(1);
        assertThat(handledByStoppingPublisher).containsExactly(eventIds.get(0));
        assertThat(findEvent(eventIds.get(0)).get("status")).isEqualTo("PUBLISHED");
        assertThat(findEvent(eventIds.get(1)).get("locked_until")).isNull();
        assertThat(findEvent(eventIds.get(2)).get("locked_until")).isNull();

        // when
        int afterRestart = publisher.publishPending(OutboxLane.DEFAULT);

        // then
        assertThat(afterRestart).isEqualTo(2);
        assertThat(handler.calledEventIds()).containsExactly(eventIds.get(1), eventIds.get(2));
    }

    @Test
    @DisplayName("[NFR-04] 종료가 이미 시작됐으면 발행기는 이벤트를 집지 않아서 임대도 걸리지 않는다")
    void doesNotClaimEventsAfterShutdownStarted() {
        // given
        List<Long> eventIds = recordEvents(2, RecordingOutboxEventHandler.EVENT_TYPE);
        ShutdownSignal signal = new ShutdownSignal();
        signal.request();
        OutboxPublisher stoppedPublisher = new OutboxPublisher(store, clock, subscriptionsOf(handler), signal);

        // when
        int processed = stoppedPublisher.publishPending(OutboxLane.DEFAULT);

        // then
        assertThat(processed).isZero();
        assertThat(handler.callCount()).isZero();
        assertThat(findEvent(eventIds.get(0)).get("locked_until")).isNull();
        assertThat(findEvent(eventIds.get(1)).get("locked_until")).isNull();
    }

    @Test
    @DisplayName("[NFR-04] 임대가 끝난 뒤 다른 발행기가 다시 집은 이벤트는, 처음 집은 발행기가 임대를 풀려 해도 풀리지 않는다")
    void releaseLeaseKeepsEventsThatAnotherPublisherClaimedAgain() {
        // given
        List<Long> eventIds = recordEvents(2, RecordingOutboxEventHandler.EVENT_TYPE);
        OutboxEventStore.Claim first = store.claim(clock.instant(), OutboxLane.DEFAULT);
        clock.advance(properties.lease().plusSeconds(1));
        OutboxEventStore.Claim second = store.claim(clock.instant(), OutboxLane.DEFAULT);

        // when
        int releasedByFirst = store.releaseLease(first.leaseUntil(), eventIds);

        // then
        assertThat(releasedByFirst).isZero();
        assertThat(lockedUntil(eventIds.get(0))).isEqualTo(second.leaseUntil());
        assertThat(store.claim(clock.instant(), OutboxLane.DEFAULT).deliveries())
                .isEmpty();

        // when
        int releasedBySecond = store.releaseLease(second.leaseUntil(), eventIds);

        // then
        assertThat(releasedBySecond).isEqualTo(2);
        assertThat(store.claim(clock.instant(), OutboxLane.DEFAULT).deliveries())
                .hasSize(2);
    }

    @Test
    @DisplayName("[NFR-04] 임대가 끝난 뒤 다른 발행기가 다시 집은 이벤트에, 처음 집은 발행기가 발행 완료를 써도 PENDING으로 남고 다시 집은 발행기의 임대가 유지된다")
    void staleLeaseHolderCannotMarkPublished() {
        // given
        long eventId = recordEvents(1, RecordingOutboxEventHandler.EVENT_TYPE).get(0);
        OutboxEventStore.Claim first = store.claim(clock.instant(), OutboxLane.DEFAULT);
        clock.advance(properties.lease().plusSeconds(1));
        OutboxEventStore.Claim second = store.claim(clock.instant(), OutboxLane.DEFAULT);

        // when
        int updated = eventMapper.markPublished(eventId, first.leaseUntil(), clock.instant());

        // then
        assertThat(updated).isZero();
        Map<String, Object> event = findEvent(eventId);
        assertThat(event.get("status")).isEqualTo("PENDING");
        assertThat(event.get("attempt_count")).isEqualTo(0);
        assertThat(event.get("published_at")).isNull();
        assertThat(lockedUntil(eventId)).isEqualTo(second.leaseUntil());
    }

    @Test
    @DisplayName("[NFR-04] 임대가 끝난 뒤 다른 발행기가 다시 집은 이벤트에, 처음 집은 발행기가 실패를 써도 시도 횟수와 임대가 바뀌지 않는다")
    void staleLeaseHolderCannotMarkFailedAttempt() {
        // given
        long eventId = recordEvents(1, RecordingOutboxEventHandler.EVENT_TYPE).get(0);
        OutboxEventStore.Claim first = store.claim(clock.instant(), OutboxLane.DEFAULT);
        clock.advance(properties.lease().plusSeconds(1));
        OutboxEventStore.Claim second = store.claim(clock.instant(), OutboxLane.DEFAULT);

        // when
        int updated = eventMapper.markFailedAttempt(
                eventId, first.leaseUntil(), "늦게 도착한 실패", false, properties.retryPolicy(), clock.instant());

        // then
        assertThat(updated).isZero();
        Map<String, Object> event = findEvent(eventId);
        assertThat(event.get("status")).isEqualTo("PENDING");
        assertThat(event.get("attempt_count")).isEqualTo(0);
        assertThat(event.get("last_error")).isNull();
        assertThat(lockedUntil(eventId)).isEqualTo(second.leaseUntil());
    }

    private List<Long> recordEvents(int count, String eventType) {
        transactionTemplate.executeWithoutResult(status -> {
            for (int sequence = 1; sequence <= count; sequence++) {
                recorder.record(eventType, AGGREGATE_TYPE, sequence, Map.of("sequence", sequence));
            }
        });
        return jdbcTemplate.queryForList("SELECT id FROM outbox_event ORDER BY id", Long.class);
    }

    private long rowOf(String subscriber) {
        return jdbcTemplate.queryForObject(
                "SELECT id FROM outbox_event WHERE event_type = ? AND subscriber = ?",
                Long.class,
                SHARED_EVENT_TYPE,
                subscriber);
    }

    private Map<String, Object> findEvent(long eventId) {
        return jdbcTemplate.queryForMap(
                "SELECT status, attempt_count, last_error, published_at, locked_until FROM outbox_event WHERE id = ?",
                eventId);
    }

    private int countEvents() {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM outbox_event", Integer.class);
    }

    private int countEventsByStatus(String status) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM outbox_event WHERE status = ?", Integer.class, status);
    }

    private int sumAttemptCount() {
        return jdbcTemplate.queryForObject("SELECT COALESCE(SUM(attempt_count), 0) FROM outbox_event", Integer.class);
    }

    private Instant lockedUntil(long eventId) {
        return jdbcTemplate
                .queryForObject("SELECT locked_until FROM outbox_event WHERE id = ?", Timestamp.class, eventId)
                .toInstant();
    }

    private List<Duration> expectedDelays(int failures) {
        List<Duration> expected = new ArrayList<>();
        Duration delay = properties.retryDelay();
        for (int attempt = 0; attempt < failures; attempt++) {
            expected.add(delay);
            delay = min(delay.multipliedBy(2), properties.retryMaxDelay());
        }
        return expected;
    }

    private static Duration min(Duration first, Duration second) {
        return first.compareTo(second) <= 0 ? first : second;
    }
}
