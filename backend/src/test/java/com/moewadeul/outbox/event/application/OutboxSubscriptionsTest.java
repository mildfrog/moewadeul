package com.moewadeul.outbox.event.application;

import static com.moewadeul.outbox.relay.application.OutboxFixture.subscriptionsOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.moewadeul.notification.event.application.OtherModuleOutboxEventHandler;
import com.moewadeul.outbox.event.application.OutboxSubscriptions.Subscription;
import com.moewadeul.outbox.event.domain.OutboxEventHandler;
import com.moewadeul.outbox.event.domain.OutboxLane;
import com.moewadeul.outbox.event.domain.OutboxMessage;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class OutboxSubscriptionsTest {

    private static final String EVENT_TYPE = "TEST_SHARED_EVENT";

    @Test
    @DisplayName("[NFR-04] 사건의 구독은 처리기가 놓인 모듈마다 하나이고, 줄은 그 처리기의 줄이다")
    void subscriptionPerModuleWithHandlerLane() {
        // given
        OtherModuleOutboxEventHandler notification = new OtherModuleOutboxEventHandler(EVENT_TYPE, OutboxLane.MAIL);
        OutboxEventHandler outbox = handler(EVENT_TYPE);
        OutboxSubscriptions subscriptions = subscriptionsOf(outbox, notification);

        // when & then
        assertThat(subscriptions.of(EVENT_TYPE))
                .containsExactly(
                        new Subscription("notification", OutboxLane.MAIL),
                        new Subscription("outbox", OutboxLane.DEFAULT));
        assertThat(subscriptions.handlerOf(EVENT_TYPE, "notification")).containsSame(notification);
        assertThat(subscriptions.handlerOf(EVENT_TYPE, "outbox")).containsSame(outbox);
        assertThat(subscriptions.handlerOf(EVENT_TYPE, "basecamp")).isEmpty();
    }

    @Test
    @DisplayName("[NFR-04] 한 모듈에 같은 사건을 받는 처리기가 둘이면 기동을 막는다")
    void duplicateSubscriptionInOneModuleFailsStartup() {
        // given
        OutboxSubscriptions subscriptions = subscriptionsOf(handler(EVENT_TYPE), handler(EVENT_TYPE));

        // when & then
        assertThatThrownBy(subscriptions::afterSingletonsInstantiated)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("eventType=" + EVENT_TYPE)
                .hasMessageContaining("subscriber=outbox");
    }

    @Test
    @DisplayName("[NFR-04] 구독이 없는 사건은 IllegalStateException을 던진다")
    void eventWithoutSubscriptionIsRejected() {
        // given
        OutboxSubscriptions subscriptions = subscriptionsOf(handler(EVENT_TYPE));

        // when & then
        assertThatThrownBy(() -> subscriptions.of("NOBODY_LISTENS"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("NOBODY_LISTENS");
    }

    private static OutboxEventHandler handler(String eventType) {
        return new OutboxEventHandler() {
            @Override
            public Set<String> eventTypes() {
                return Set.of(eventType);
            }

            @Override
            public void handle(OutboxMessage message) {}
        };
    }
}
