package com.moewadeul.member.password.domain;

public final class PasswordResetEventsFixture {

    public static final String EVENT_TYPE = PasswordResetEvents.EVENT_TYPE;
    public static final String AGGREGATE_TYPE = PasswordResetEvents.AGGREGATE_TYPE;

    private PasswordResetEventsFixture() {}

    public static Object payload() {
        return new PasswordResetEvents.Payload();
    }
}
