package it.bitrule.stray.proxy.handler;

import dev.waterdog.waterdogpe.ProxyServer;
import dev.waterdog.waterdogpe.network.connection.handler.IReconnectHandler;
import dev.waterdog.waterdogpe.network.serverinfo.ServerInfo;
import dev.waterdog.waterdogpe.player.ProxiedPlayer;
import it.bitrule.stray.common.server.ServerStatus;
import lombok.NonNull;

public final class ReconnectHandler extends Balancer implements IReconnectHandler {

    public ReconnectHandler(@NonNull String defaultGroup) {
        super(defaultGroup);
    }

    @Override
    public ServerInfo getFallbackServer(ProxiedPlayer proxiedPlayer, ServerInfo oldServerInfo, String s) {
        if (!s.equalsIgnoreCase("Hub")) {
            proxiedPlayer.sendMessage(s);
        }

        if (isLocked(proxiedPlayer)) return null;

        lock(proxiedPlayer);

        ServerStatus available = proxiedPlayer.hasPermission("stray.maintance.bypass") ? ServerStatus.MAINTENANCE : ServerStatus.ONLINE;

        it.bitrule.stray.common.server.ServerInfo serverInfo = getLowestServer(oldServerInfo.getServerName(), available);
        if (serverInfo == null) return null;
        if (available.ordinal() > serverInfo.getServerStatus().ordinal()) return null;
        if (serverInfo.getName().equals(oldServerInfo.getServerName())) return null;

        return ProxyServer.getInstance().getServerInfo(serverInfo.getName());
    }
}