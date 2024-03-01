package it.bitrule.stray.server.metrics;

import cn.nukkit.Server;
import cn.nukkit.level.Level;
import io.prometheus.client.Gauge;
import it.bitrule.stray.common.StrayAPI;
import it.bitrule.stray.common.metrics.impl.Metric;

public final class TotalEntitiesMetrics extends Metric {

    public TotalEntitiesMetrics() {
        super(Gauge.build()
                .name(Metric.prefix("entities_loaded_total"))
                .help("Server entities loaded")
                .labelNames("server_id")
                .create());
    }

    @Override
    public void doCollect() {
        int totalEntities = 0;
        for (Level level : Server.getInstance().getLevels().values()) {
            totalEntities += level.getEntities().length;
        }

        this.collector.labels(StrayAPI.getInstance().getServerName()).set(totalEntities);
    }
}