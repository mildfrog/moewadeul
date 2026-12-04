package com.moewadeul.common.external;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("moewadeul.external-api")
public record ExternalApiProperties(
        @DefaultValue("10") int maxConcurrentCalls,
        @DefaultValue("30s") Duration failureCooldown) {

    // @ConcurrencyLimit이 같은 키를 읽는다. 0이나 음수면 모든 호출을 막거나 한도를 없애므로 기동할 때 막는다.
    public ExternalApiProperties {
        if (maxConcurrentCalls < 1) {
            throw new IllegalArgumentException("moewadeul.external-api.maxConcurrentCalls must be positive");
        }
        if (failureCooldown.isNegative()) {
            throw new IllegalArgumentException("moewadeul.external-api.failureCooldown must not be negative");
        }
    }
}
