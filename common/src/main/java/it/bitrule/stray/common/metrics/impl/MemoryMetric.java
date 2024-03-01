package it.bitrule.stray.common.metrics.impl;

import io.prometheus.client.Gauge;
import it.bitrule.stray.common.StrayAPI;

public final class MemoryMetric extends Metric {

    public MemoryMetric() {
        super(Gauge.build()
                .name(prefix("jvm_memory"))
                .help("JVM memory usage")
                .labelNames("server_id", "type")
                .create()
        );
    }

    @Override
    public void doCollect() {
        String serverName = StrayAPI.getInstance().getServerName();
        Runtime runtime = Runtime.getRuntime();

        this.collector.labels(serverName, "max").set(runtime.maxMemory());
        this.collector.labels(serverName, "free").set(runtime.freeMemory());
        this.collector.labels(serverName, "allocated").set(runtime.totalMemory());
        this.collector.labels(serverName, "used").set(runtime.totalMemory() - runtime.freeMemory());
    }
}
