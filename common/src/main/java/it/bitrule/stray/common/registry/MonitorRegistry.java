package it.bitrule.stray.common.registry;

import it.bitrule.stray.common.StrayAPI;
import it.bitrule.stray.common.protocol.ResponseServerUpdatePacket;
import it.bitrule.stray.common.server.ServerInfo;
import it.bitrule.stray.common.server.ServerStatus;
import it.bitrule.stray.common.utils.concurrency.ConcurrentObjectCache;
import it.bitrule.stray.common.utils.concurrency.ObjectCache;
import it.bitrule.stray.common.utils.scheduler.TaskScheduler;
import lombok.Getter;
import lombok.NonNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiConsumer;

@Getter
public final class MonitorRegistry {

    @Getter private final static @NonNull MonitorRegistry instance = new MonitorRegistry();

    /**
     * The server info object cache
     */
    private final @NonNull ObjectCache<String, ServerInfo> serverInfoObjectCache = new ConcurrentObjectCache<>();

    /**
     * The server status change consumer
     * ServerInfo - The server info
     * ServerStatus - The new status
     */
    private @Nullable BiConsumer<ServerInfo, ServerStatus> serverStatusChangeConsumer;

    /**
     * Load the monitor registry
     * @param serverStatusChangeConsumer The server status change consumer
     */
    public void load(@NonNull BiConsumer<ServerInfo, ServerStatus> serverStatusChangeConsumer) {
        this.serverStatusChangeConsumer = serverStatusChangeConsumer;

        if (!StrayAPI.getInstance().getServerGroup().equalsIgnoreCase("proxies")) return;

        TaskScheduler.getInstance().repeating(
                () -> {
                    for (ServerInfo serverInfo : this.serverInfoObjectCache.values()) {
                        if (serverInfo.isForceClosed() || serverInfo.isManuallyClosed()) continue;

                        long diff = System.currentTimeMillis() - serverInfo.getLastHandshakeUpdate();
                        if (diff <= 1000) continue;

                        serverInfo.setForceClosed(true);
                        serverInfo.setManuallyClosed(false);

                        System.out.println("Offline");

                        StrayAPI.getPublisherRepository().publish(
                                ResponseServerUpdatePacket.create(
                                        serverInfo.getName(),
                                        ServerStatus.OFFLINE,
                                        0,
                                        0
                                ),
                                false
                        );
                    }
                },
                5
        );
    }

    /**
     * This method is called when a server status change
     * @param serverInfo The server info
     * @param newStatus The new status
     */
    public void onServerStatusChange(@NonNull ServerInfo serverInfo, @NonNull ServerStatus newStatus) {
        if (this.serverStatusChangeConsumer == null) return;

        this.serverStatusChangeConsumer.accept(serverInfo, newStatus);
    }
}