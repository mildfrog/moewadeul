package com.moewadeul.publicdata.application.forest;

import java.nio.file.Path;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("moewadeul.publicdata.forest-standard")
record ForestStandardLoadProperties(
        Path file, @DefaultValue("30m") Duration staleAfter) {

    static final String FILE_PROPERTY = "moewadeul.publicdata.forest-standard.file";

    public ForestStandardLoadProperties {
        if (staleAfter.isZero() || staleAfter.isNegative()) {
            throw new IllegalArgumentException("moewadeul.publicdata.forest-standard.staleAfter must be positive");
        }
    }
}
