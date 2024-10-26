package it.bitrule.stray.proxy;

import dev.waterdog.waterdogpe.event.defaults.PlayerDisconnectedEvent;
import dev.waterdog.waterdogpe.event.defaults.ServerTransferRequestEvent;
import dev.waterdog.waterdogpe.plugin.Plugin;
import it.bitrule.stray.common.StrayAPI;
import it.bitrule.stray.common.metrics.MetricsService;
import it.bitrule.stray.common.registry.MonitorRegistry;
import it.bitrule.stray.common.server.ServerInfo;
import it.bitrule.stray.common.server.ServerStatus;
import it.bitrule.stray.common.utils.concurrency.Promise;
import it.bitrule.stray.common.utils.logger.ExceptionLogger;
import it.bitrule.stray.proxy.handler.JoinHandler;
import it.bitrule.stray.proxy.handler.ReconnectHandler;
import it.bitrule.stray.proxy.handler.protocol.QueuePacketHandler;
import it.bitrule.stray.proxy.listener.PlayerDisconnectedListener;
import it.bitrule.stray.proxy.listener.ServerTransferRequestListener;
import it.bitrule.stray.proxy.metrics.ProxyNetworkMetrics;
import it.bitrule.stray.proxy.metrics.QueueMetrics;
import it.bitrule.stray.proxy.utils.ProxyConfiguration;
import lombok.NonNull;
import org.jetbrains.annotations.Nullable;

public final class StrayProxy extends Plugin {

    private static @Nullable StrayProxy instance;

    public static @NonNull StrayProxy getInstance() {
        if (instance == null) {
            throw new IllegalStateException("Plugin not initialized");
        }

        return instance;
    }

    @Override
    public void onEnable() {
        instance = this;

        this.saveResource("config.yml");

        Thread.setDefaultUncaughtExceptionHandler(new ExceptionLogger(
                this.getConfig().getString("server.name"),
                this.getConfig().getString("webhook-uri")
        ));

        ProxyNetworkMetrics proxyNetworkMetrics = new ProxyNetworkMetrics(this.getConfig().getString("server.name"));

        MetricsService.getInstance().registerMetric(proxyNetworkMetrics);
        MetricsService.getInstance().registerMetric(new QueueMetrics());

        this.getProxy().setNetworkMetrics(proxyNetworkMetrics);

        StrayAPI.getInstance().start(new ProxyConfiguration(this.getConfig()));
        StrayAPI.getPublisherRepository().addPacketHandler(new QueuePacketHandler());

        MonitorRegistry.getInstance().load(this::onServerStatusChange);

        this.getProxy().getEventManager().subscribe(ServerTransferRequestEvent.class, ServerTransferRequestListener::onServerTransferRequestEvent);
        this.getProxy().getEventManager().subscribe(PlayerDisconnectedEvent.class, PlayerDisconnectedListener::onPlayerDisconnectedEvent);

        String defaultGroup = this.getConfig().getString("server.default-group");
        if (defaultGroup == null) {
            throw new IllegalStateException("Default group not set");
        }

        this.getProxy().setReconnectHandler(new ReconnectHandler(defaultGroup));
        this.getProxy().setJoinHandler(new JoinHandler(defaultGroup));

        this.getProxy().getScheduler().scheduleRepeating(
                () -> {
                    for (ServerInfo serverInfo : MonitorRegistry.getInstance().getServerInfoObjectCache().values()) {
                        serverInfo.poll();
                    }
                },
                35,
                true
        );
    }

    /**
     * Called when a server status change is detected
     * @param serverInfo the server info
     * @param newServerStatus the new server status
     */
    private void onServerStatusChange(@NonNull ServerInfo serverInfo, @NonNull ServerStatus newServerStatus) {
        if (serverInfo.getServerStatus().equals(newServerStatus)) return;

        boolean timeout = serverInfo.isForceClosed() && newServerStatus.equals(ServerStatus.OFFLINE);

        this.getLogger().info(String.format(
                switch (newServerStatus) {
                    case ONLINE -> StrayAPI.SERVER_MONITOR_ONLINE;
                    case MAINTENANCE -> StrayAPI.SERVER_MONITOR_WHITELISTED;
                    case OFFLINE -> timeout ? StrayAPI.SERVER_MONITOR_TIMEOUT : StrayAPI.SERVER_MONITOR_OFFLINE;
                },
                serverInfo.getName()
        ));

        if (serverInfo.getServerStatus().equals(ServerStatus.ONLINE) && newServerStatus.equals(ServerStatus.MAINTENANCE)) return;

        this.getLogger().info(String.format(
                switch (newServerStatus) {
                    case ONLINE, MAINTENANCE -> StrayAPI.SERVER_MONITOR_ADDED;
                    case OFFLINE -> StrayAPI.SERVER_MONITOR_REMOVED;
                },
                serverInfo.getName(),
                serverInfo.getGroup()
        ));
    }

    @Override
    public void onDisable() {
        StrayAPI.getInstance().shutdown();

        Promise.shutdown();
    }
}