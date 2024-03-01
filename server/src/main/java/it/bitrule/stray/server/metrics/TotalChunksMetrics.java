package it.bitrule.stray.server.metrics;

import cn.nukkit.Server;
import cn.nukkit.level.Level;
import io.prometheus.client.Gauge;
import it.bitrule.stray.common.StrayAPI;
import it.bitrule.stray.common.metrics.impl.Metric;

public final class TotalChunksMetrics extends Metric {

    public TotalChunksMetrics() {
        super(Gauge.build()
                .name(Metric.prefix("chunks_loaded_total"))
                .help("Server chunks loaded")
                .labelNames("server_id")
                .create());
    }

    @Override
    public void doCollect() {
        int totalChunks = 0;
        for (Level level : Server.getInstance().getLevels().values()) {
            totalChunks += level.getChunks().size();
        }

        this.collector.labels(StrayAPI.getInstance().getServerName()).set(totalChunks);
    }
}