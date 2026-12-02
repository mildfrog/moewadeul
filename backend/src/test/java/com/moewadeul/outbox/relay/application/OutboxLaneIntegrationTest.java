package com.moewadeul.outbox.relay.application;

import static com.moewadeul.common.testsupport.OutboxEventRowFixture.anOutboxEvent;
import static com.moewadeul.outbox.relay.application.OutboxFixture.subscriptionsOf;
import static org.assertj.core.api.Assertions.assertThat;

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
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

@Tag("concurrency")
@IntegrationTest
class OutboxLaneIntegrationTest {

    private static final String AGGREGATE_TYPE = "TEST_AGGREGATE";
    private static final String MAIL_EVENT_TYPE = "TEST_MAIL_EVENT";
    private static final String DEFAULT_EVENT_TYPE = "TEST_DEFAULT_EVENT";
    private static final String SHARED_EVENT_TYPE = "TEST_SHARED_EVENT";
    private static final String UNKNOWN_EVENT_TYPE = "UNKNOWN_EVENT";
    private static final long TIMEOUT_SECONDS = 30;

    @Autowired
    private OutboxEventStore store;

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

    private final CountDownLatch mailHandlerEntered = new CountDownLatch(1);
    private final CountDownLatch releaseMailHandler = new CountDownLatch(1);

    @Test
    @DisplayName("[NFR-04] 메일 줄 처리기가 멈춰 있어도 기본 줄 이벤트는 바로 발행된다")
    void blockedMailLaneDoesNotStopDefaultLane() throws Exception {
        // given
        OutboxSubscriptions subscriptions = subscriptionsOf(blockingMailHandler(), defaultHandler());
        long mailEventId = record(subscriptions, MAIL_EVENT_TYPE);
        long defaultEventId = record(subscriptions, DEFAULT_EVENT_TYPE);
        OutboxPublisher publisher = publisher(subscriptions);
        ExecutorService executor = Executors.newSingleThreadExecutor();

        try {
            Future<Integer> mailLane = executor.submit(() -> publisher.publishPending(OutboxLane.MAIL));
            assertThat(mailHandlerEntered.await(TIMEOUT_SECONDS, TimeUnit.SECONDS))
                    .isTrue();

            // when
            int defaultProcessed = publisher.publishPending(OutboxLane.DEFAULT);

            // then
            assertThat(defaultProcessed).isEqualTo(1);
            assertThat(status(defaultEventId)).isEqualTo("PUBLISHED");
            assertThat(status(mailEventId)).isEqualTo("PENDING");

            releaseMailHandler.countDown();
            assertThat(mailLane.get(TIMEOUT_SECONDS, TimeUnit.SECONDS)).isEqualTo(1);
            assertThat(status(mailEventId)).isEqualTo("PUBLISHED");
        } finally {
            releaseMailHandler.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    @DisplayName("[NFR-04] 각 줄은 자기 줄 이벤트만 집는다")
    void eachLaneClaimsOnlyItsOwnEvents() {
        // given
        OutboxSubscriptions subscriptions = subscriptionsOf(blockingMailHandler(), defaultHandler());
        long mailEventId = record(subscriptions, MAIL_EVENT_TYPE);
        long defaultEventId = record(subscriptions, DEFAULT_EVENT_TYPE);
        releaseMailHandler.countDown();
        OutboxPublisher publisher = publisher(subscriptions);

        // when
        int mailProcessed = publisher.publishPending(OutboxLane.MAIL);

        // then
        assertThat(mailProcessed).isEqualTo(1);
        assertThat(status(mailEventId)).isEqualTo("PUBLISHED");
        assertThat(status(defaultEventId)).isEqualTo("PENDING");

        // when
        int defaultProcessed = publisher.publishPending(OutboxLane.DEFAULT);

        // then
        assertThat(defaultProcessed).isEqualTo(1);
        assertThat(status(defaultEventId)).isEqualTo("PUBLISHED");
        assertThat(publisher.publishPending(OutboxLane.MAIL)).isZero();
    }

    @Test
    @DisplayName("[NFR-04] 처리기가 없는 기본 줄 행은 기본 줄이 집어 처리기 없음 오류로 기록하고 메일 줄은 건드리지 않는다")
    void eventWithoutHandlerStaysInDefaultLane() {
        // given
        long eventId = outboxFixture.insert(anOutboxEvent().eventType(UNKNOWN_EVENT_TYPE));
        OutboxPublisher publisher = publisher(subscriptionsOf(blockingMailHandler(), defaultHandler()));

        // when
        int mailProcessed = publisher.publishPending(OutboxLane.MAIL);

        // then
        assertThat(mailProcessed).isZero();
        assertThat(attemptCount(eventId)).isZero();

        // when
        int defaultProcessed = publisher.publishPending(OutboxLane.DEFAULT);

        // then
        assertThat(defaultProcessed).isEqualTo(1);
        assertThat(attemptCount(eventId)).isEqualTo(1);
        assertThat(lastError(eventId)).isEqualTo("no handler for " + UNKNOWN_EVENT_TYPE + "/outbox");
    }

    @Test
    @DisplayName("[NFR-04] 한 사건을 메일 처리기와 기본 처리기가 함께 구독하면 메일 구독 행은 메일 줄이, 기본 구독 행은 기본 줄이 집는다")
    void sharedEventIsSplitIntoLanesBySubscriber() {
        // given
        OtherModuleOutboxEventHandler mailSubscriber =
                new OtherModuleOutboxEventHandler(SHARED_EVENT_TYPE, OutboxLane.MAIL);
        OutboxSubscriptions subscriptions = subscriptionsOf(mailSubscriber, sharedDefaultHandler());
        transactionTemplate.executeWithoutResult(
                status -> recorder(subscriptions).record(SHARED_EVENT_TYPE, AGGREGATE_TYPE, 1L, Map.of("sequence", 1)));
        long mailRowId = rowOf(OtherModuleOutboxEventHandler.SUBSCRIBER);
        long defaultRowId = rowOf("outbox");
        OutboxPublisher publisher = publisher(subscriptions);

        // when
        int mailProcessed = publisher.publishPending(OutboxLane.MAIL);

        // then
        assertThat(mailProcessed).isEqualTo(1);
        assertThat(mailSubscriber.calledEventIds()).containsExactly(mailRowId);
        assertThat(status(mailRowId)).isEqualTo("PUBLISHED");
        assertThat(status(defaultRowId)).isEqualTo("PENDING");

        // when
        int defaultProcessed = publisher.publishPending(OutboxLane.DEFAULT);

        // then
        assertThat(defaultProcessed).isEqualTo(1);
        assertThat(status(defaultRowId)).isEqualTo("PUBLISHED");
    }

    private OutboxPublisher publisher(OutboxSubscriptions subscriptions) {
        return new OutboxPublisher(store, clock, subscriptions, new ShutdownSignal());
    }

    private OutboxEventRecorder recorder(OutboxSubscriptions subscriptions) {
        return new OutboxEventRecorder(repository, subscriptions, jsonMapper, clock);
    }

    private OutboxEventHandler blockingMailHandler() {
        return new OutboxEventHandler() {
            @Override
            public Set<String> eventTypes() {
                return Set.of(MAIL_EVENT_TYPE);
            }

            @Override
            public OutboxLane lane() {
                return OutboxLane.MAIL;
            }

            @Override
            public void handle(OutboxMessage message) {
                mailHandlerEntered.countDown();
                try {
                    releaseMailHandler.await(TIMEOUT_SECONDS, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        };
    }

    private static OutboxEventHandler defaultHandler() {
        return new OutboxEventHandler() {
            @Override
            public Set<String> eventTypes() {
                return Set.of(DEFAULT_EVENT_TYPE);
            }

            @Override
            public void handle(OutboxMessage message) {}
        };
    }

    private static OutboxEventHandler sharedDefaultHandler() {
        return new OutboxEventHandler() {
            @Override
            public Set<String> eventTypes() {
                return Set.of(SHARED_EVENT_TYPE);
            }

            @Override
            public void handle(OutboxMessage message) {}
        };
    }

    private long rowOf(String subscriber) {
        return jdbcTemplate.queryForObject(
                "SELECT id FROM outbox_event WHERE event_type = ? AND subscriber = ?",
                Long.class,
                SHARED_EVENT_TYPE,
                subscriber);
    }

    private long record(OutboxSubscriptions subscriptions, String eventType) {
        transactionTemplate.executeWithoutResult(
                status -> recorder(subscriptions).record(eventType, AGGREGATE_TYPE, 1L, Map.of("sequence", 1)));
        return jdbcTemplate.queryForObject(
                "SELECT MAX(id) FROM outbox_event WHERE event_type = ?", Long.class, eventType);
    }

    private String status(long eventId) {
        return jdbcTemplate.queryForObject("SELECT status FROM outbox_event WHERE id = ?", String.class, eventId);
    }

    private int attemptCount(long eventId) {
        return jdbcTemplate.queryForObject(
                "SELECT attempt_count FROM outbox_event WHERE id = ?", Integer.class, eventId);
    }

    private String lastError(long eventId) {
        return jdbcTemplate.queryForObject("SELECT last_error FROM outbox_event WHERE id = ?", String.class, eventId);
    }
}
