package com.moewadeul.publicdata.forest.domain;

import java.nio.file.Path;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("moewadeul.publicdata.forest-standard")
public record ForestStandardLoadProperties(
        Path file, @DefaultValue("30m") Duration staleAfter) {

    public static final String FILE_PROPERTY = "moewadeul.publicdata.forest-standard.file";

    public ForestStandardLoadProperties {
        if (staleAfter.isZero() || staleAfter.isNegative()) {
            throw new IllegalArgumentException("moewadeul.publicdata.forest-standard.staleAfter must be positive");
        }
    }
}
