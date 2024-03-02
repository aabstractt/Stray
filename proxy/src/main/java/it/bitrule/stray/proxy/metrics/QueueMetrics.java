package it.bitrule.stray.proxy.metrics;

import io.prometheus.client.Gauge;
import it.bitrule.stray.common.metrics.impl.Metric;
import it.bitrule.stray.common.registry.MonitorRegistry;
import it.bitrule.stray.common.server.ServerInfo;
import lombok.NonNull;

import java.util.HashMap;
import java.util.Map;

public final class QueueMetrics extends Metric {

    private final @NonNull Map<String, Integer> priorities = new HashMap<>() {{
        put("Default", 0);
        put("Booster", 1);
        put("Venus", 2);
        put("Mercury", 3);
        put("Saturn", 4);
        put("Moon", 5);
        put("Infinity", 6);
        put("Mini_YT", 7);
        put("YouTuber", 8);
        put("Galaxy", 9);
        put("Universe", 10);
        put("Streamer", 11);
        put("Famous", 12);
        put("Partner", 13);
    }};

    public QueueMetrics() {
        super(Gauge.build()
                .name(prefix("queue_monitor"))
                .help("JVM memory usage")
                .labelNames("server_id", "group")
                .create()
        );
    }

    @Override
    public void doCollect() {
        for (ServerInfo serverInfo : MonitorRegistry.getInstance().getServerInfoObjectCache().values()) {
            if (serverInfo.getGroup().equalsIgnoreCase("Lobbies")) continue;
            if (serverInfo.getGroup().equalsIgnoreCase("DEV")) continue;

            for (Map.Entry<String, Integer> entry : this.priorities.entrySet()) {
                this.collector.labels(serverInfo.getName(), entry.getKey()).set(serverInfo.getQueueSlots().stream()
                        .filter(queueSlot -> queueSlot.getPriority() == entry.getValue())
                        .count()
                );
            }
        }
    }
}