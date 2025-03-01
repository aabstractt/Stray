package it.bitrule.stray.server.metrics;

import cn.nukkit.Server;
import io.prometheus.client.Gauge;
import it.bitrule.stray.common.StrayAPI;
import it.bitrule.stray.common.metrics.impl.Metric;

public final class PlayersOnlineTotal extends Metric {

    public PlayersOnlineTotal() {
        super(Gauge.build()
                .name(prefix("proxy_players_online_total"))
                .help("Players currently online per server")
                .labelNames("server_id")
                .create()
        );
    }

    @Override
    public void doCollect() {
        this.collector.labels(StrayAPI.getInstance().getServerName()).set(Server.getInstance().getOnlinePlayers().size());
    }
}