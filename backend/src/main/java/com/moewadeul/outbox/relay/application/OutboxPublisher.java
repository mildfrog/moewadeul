package com.moewadeul.outbox.relay.application;

import com.moewadeul.common.error.UniqueViolations;
import com.moewadeul.common.mail.MailDeliveryException;
import com.moewadeul.common.scheduling.ShutdownSignal;
import com.moewadeul.outbox.event.application.OutboxSubscriptions;
import com.moewadeul.outbox.event.domain.OutboxEventHandler;
import com.moewadeul.outbox.event.domain.OutboxLane;
import com.moewadeul.outbox.event.domain.OutboxMessage;
import com.moewadeul.outbox.relay.application.OutboxEventStore.Delivery;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
class OutboxPublisher {

    private static final int MAX_ERROR_LENGTH = 2000;

    private final OutboxEventStore store;
    private final Clock clock;
    private final OutboxSubscriptions subscriptions;
    private final ShutdownSignal shutdownSignal;

    public OutboxPublisher(
            OutboxEventStore store, Clock clock, OutboxSubscriptions subscriptions, ShutdownSignal shutdownSignal) {
        this.store = store;
        this.clock = clock;
        this.subscriptions = subscriptions;
        this.shutdownSignal = shutdownSignal;
    }

    public int publishPending(OutboxLane lane) {
        if (shutdownSignal.isRequested()) {
            return 0;
        }
        OutboxEventStore.Claim claim = store.claim(clock.instant(), lane);
        List<Delivery> deliveries = claim.deliveries();
        int processed = 0;
        while (processed < deliveries.size() && !shutdownSignal.isRequested()) {
            publish(claim.leaseUntil(), deliveries.get(processed));
            processed++;
        }
        if (processed < deliveries.size()) {
            releaseUnprocessed(claim, processed);
        }
        return processed;
    }

    public void releaseLeasesOfPreviousRun() {
        int released = store.releaseLeasesOfPreviousRun();
        if (released > 0) {
            log.warn("outbox leases of previous run released count={}", released);
        }
    }

    private void releaseUnprocessed(OutboxEventStore.Claim claim, int processed) {
        List<Long> unprocessedIds = claim
                .deliveries()
                .subList(processed, claim.deliveries().size())
                .stream()
                .map(delivery -> delivery.message().eventId())
                .toList();
        int released = store.releaseLease(claim.leaseUntil(), unprocessedIds);
        log.info(
                "outbox publisher stopped for shutdown processed={} unprocessed={} released={}",
                processed,
                unprocessedIds.size(),
                released);
    }

    private void publish(Instant leaseUntil, Delivery delivery) {
        OutboxMessage message = delivery.message();
        Optional<Failure> failure = handle(delivery);
        if (failure.isEmpty()) {
            store.markPublished(message.eventId(), leaseUntil);
            return;
        }
        log.warn(
                "outbox event failed eventId={} eventType={} subscriber={} transient={}",
                message.eventId(),
                message.eventType(),
                delivery.subscriber(),
                failure.get().transientFailure());
        store.markFailedAttempt(
                message.eventId(),
                leaseUntil,
                failure.get().error(),
                failure.get().transientFailure());
    }

    private Optional<Failure> handle(Delivery delivery) {
        OutboxMessage message = delivery.message();
        Optional<OutboxEventHandler> handler = subscriptions.handlerOf(message.eventType(), delivery.subscriber());
        if (handler.isEmpty()) {
            return Optional.of(new Failure(
                    truncate("no handler for " + message.eventType() + "/" + delivery.subscriber()), false));
        }
        try {
            handler.get().handle(message);
            return Optional.empty();
        } catch (Exception e) {
            return Optional.of(new Failure(describe(e), MailDeliveryException.isTransient(e)));
        }
    }

    private static String describe(Exception e) {
        String message = e.getMessage();
        String description = e.getClass().getSimpleName() + (message == null ? "" : ": " + message);
        return truncate(UniqueViolations.redactValues(description));
    }

    private static String truncate(String text) {
        return text.length() <= MAX_ERROR_LENGTH ? text : text.substring(0, MAX_ERROR_LENGTH);
    }

    private record Failure(String error, boolean transientFailure) {}
}
