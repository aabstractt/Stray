package it.bitrule.stray.server.metrics;

import cn.nukkit.Server;
import io.prometheus.client.Gauge;
import it.bitrule.stray.common.StrayAPI;
import it.bitrule.stray.common.metrics.impl.Metric;

public final class TicksPerSecondMetrics extends Metric {

    public TicksPerSecondMetrics() {
        super(Gauge.build()
                .name(Metric.prefix("server_tps"))
                .help("Server ticks per second")
                .labelNames("server_id")
                .create());
    }

    @Override
    public void doCollect() {
        this.collector.labels(StrayAPI.getInstance().getServerName()).set(Server.getInstance().getTicksPerSecond());
    }
}