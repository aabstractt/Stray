package it.bitrule.stray.proxy.listener;

import dev.waterdog.waterdogpe.event.defaults.ServerTransferRequestEvent;
import dev.waterdog.waterdogpe.network.serverinfo.ServerInfo;
import dev.waterdog.waterdogpe.player.ProxiedPlayer;
import it.bitrule.stray.common.registry.MonitorRegistry;
import it.bitrule.stray.common.server.ServerStatus;
import lombok.NonNull;

public final class ServerTransferRequestListener {

    public static void onServerTransferRequestEvent(@NonNull ServerTransferRequestEvent ev) {
        ProxiedPlayer proxiedPlayer = ev.getPlayer();
        if (!proxiedPlayer.isConnected()) return;

        ServerInfo targetServer = ev.getTargetServer();
        if (targetServer == null) {
            ev.setCancelled();

            return;
        }

        MonitorRegistry.getInstance()
                .getServerInfoObjectCache()
                .findById(targetServer.getServerName().toLowerCase())
                .ifPresentOrElse(
                        localServerInfo -> {
                            if (!localServerInfo.getServerStatus().equals(ServerStatus.OFFLINE)) return;

                            ev.setCancelled();
                        },
                        ev::setCancelled
                );
    }
}