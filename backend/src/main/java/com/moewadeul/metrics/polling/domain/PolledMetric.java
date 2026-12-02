package com.moewadeul.metrics.polling.domain;

import com.moewadeul.common.module.ModuleApi;

@ModuleApi
public interface PolledMetric {

    String job();

    void refresh();
}
