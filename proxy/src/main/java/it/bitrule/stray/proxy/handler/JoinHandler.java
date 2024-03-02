package it.bitrule.stray.proxy.handler;

import dev.waterdog.waterdogpe.ProxyServer;
import dev.waterdog.waterdogpe.network.connection.handler.IJoinHandler;
import dev.waterdog.waterdogpe.network.serverinfo.ServerInfo;
import dev.waterdog.waterdogpe.player.ProxiedPlayer;
import it.bitrule.stray.common.server.ServerStatus;
import lombok.NonNull;

public final class JoinHandler extends Balancer implements IJoinHandler {

    public JoinHandler(@NonNull String defaultGroup) {
        super(defaultGroup);
    }

    @Override
    public ServerInfo determineServer(ProxiedPlayer proxiedPlayer) {
        lock(proxiedPlayer);

        ServerStatus available = proxiedPlayer.hasPermission("stray.maintance.bypass") ? ServerStatus.MAINTENANCE : ServerStatus.ONLINE;
        System.out.println("available > " + available);

        it.bitrule.stray.common.server.ServerInfo serverInfo = getLowestServer(null, available);
        System.out.println("server available? " + serverInfo);

        if (serverInfo == null) return null;
        if (available.ordinal() > serverInfo.getServerStatus().ordinal()) {
            System.out.println("server status not available");
            return null;
        }

        return ProxyServer.getInstance().getServerInfo(serverInfo.getName());
    }
}