package com.moewadeul.aisearch.interpret;

public final class OpenAiFixture {

    private OpenAiFixture() {}

    public static Class<?> interpreterType() {
        return OpenAiSpotQueryInterpreter.class;
    }
}
