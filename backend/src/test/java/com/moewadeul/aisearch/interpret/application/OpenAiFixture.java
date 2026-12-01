package com.moewadeul.aisearch.interpret.application;

public final class OpenAiFixture {

    private OpenAiFixture() {}

    public static Class<?> interpreterType() {
        return OpenAiSpotQueryInterpreter.class;
    }
}
