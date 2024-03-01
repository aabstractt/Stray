package it.bitrule.stray.common.metrics.impl;

import io.prometheus.client.CollectorRegistry;
import io.prometheus.client.Gauge;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public abstract class Metric {

    private final static @NonNull String COMMON_PREFIX = "mc_";

    protected final @NonNull Gauge collector;

    public abstract void doCollect();

    public void register() {
        CollectorRegistry.defaultRegistry.register(collector);
    }

    protected static String prefix(@NonNull String name) {
        return COMMON_PREFIX + name;
    }
}