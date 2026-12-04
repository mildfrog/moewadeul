package com.moewadeul.metrics.polling.domain;

import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
public interface PolledMetric {

    String job();

    void refresh();
}
