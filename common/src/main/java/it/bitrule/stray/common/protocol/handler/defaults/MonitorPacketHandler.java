package it.bitrule.stray.common.protocol.handler.defaults;

import it.bitrule.stray.common.StrayAPI;
import it.bitrule.stray.common.protocol.ResponseServerUpdatePacket;
import it.bitrule.stray.common.protocol.ServerHandshakePacket;
import it.bitrule.stray.common.protocol.SingleServerClosedPacket;
import it.bitrule.stray.common.protocol.handler.InboundHandler;
import it.bitrule.stray.common.registry.MonitorRegistry;
import it.bitrule.stray.common.server.ServerInfo;
import it.bitrule.stray.common.server.ServerStatus;
import lombok.NonNull;

public final class MonitorPacketHandler {

    @InboundHandler
    public void onServerHandshakePacket(@NonNull ServerHandshakePacket packet) {
        String serverName = packet.getServerName();
        String serverGroup = packet.getServerGroup();
        if (serverName == null || serverGroup == null) {
            throw new NullPointerException("The server name or group is null");
        }

        if (serverName.equals(StrayAPI.getInstance().getServerName())) return;

        ServerInfo serverInfo = MonitorRegistry.getInstance()
                .getServerInfoObjectCache()
                .findById(serverName.toLowerCase())
                .orElse(null);
        if (serverInfo == null) {
            MonitorRegistry.getInstance()
                    .getServerInfoObjectCache()
                    .add(serverName.toLowerCase(), new ServerInfo(serverName, serverGroup));

            return;
        }

        long now = System.currentTimeMillis();

        serverInfo.setLastHandshakeUpdate(now);

        if (!serverInfo.isForceClosed() && !serverInfo.isManuallyClosed()) return;

        serverInfo.setForceClosed(false);
        serverInfo.setManuallyClosed(false);
        serverInfo.setServerStatus(ServerStatus.ONLINE);
        serverInfo.setStartedAt(now);
        serverInfo.setLastUpdate(now);

        MonitorRegistry.getInstance().onServerStatusChange(
                serverInfo,
                ServerStatus.ONLINE
        );
    }

    @InboundHandler
    public void onResponseServerUpdatePacket(@NonNull ResponseServerUpdatePacket packet) {
        String serverName = packet.getServerName();
        ServerStatus serverStatus = packet.getServerStatus();

        if (serverName == null || serverStatus == null) {
            throw new NullPointerException("The server name, group or status is null");
        }

        if (serverName.equals(StrayAPI.getInstance().getServerName())) return;

        MonitorRegistry.getInstance()
                .getServerInfoObjectCache()
                .findById(serverName.toLowerCase())
                .ifPresent(serverInfo -> {
                    serverInfo.setServerStatus(serverStatus);

                    serverInfo.setCurrentPlayers(packet.getCurrentPlayers());
                    serverInfo.setMaxSlots(packet.getMaxSlots());

                    serverInfo.setLastUpdate(System.currentTimeMillis());

                    ServerStatus oldServerStatus = serverInfo.getServerStatus();
                    if (oldServerStatus.equals(serverStatus)) return;

                    if (!serverInfo.isManuallyClosed()) {
                        serverInfo.setForceClosed(serverStatus.equals(ServerStatus.OFFLINE));
                    } else {
                        serverInfo.setManuallyClosed(serverStatus.equals(ServerStatus.OFFLINE));
                    }

                    MonitorRegistry.getInstance().onServerStatusChange(
                            serverInfo,
                            serverStatus
                    );

                    serverInfo.setServerStatus(serverStatus);
                });
    }

    @InboundHandler
    public void onSingleServerClosedPacket(@NonNull SingleServerClosedPacket packet) {
        if (!packet.isServerSide()) return;

        String serverName = packet.getServerName();
        if (serverName == null) return;

        MonitorRegistry.getInstance()
                .getServerInfoObjectCache()
                .findById(serverName.toLowerCase())
                .ifPresent(serverInfo -> {
                    serverInfo.setManuallyClosed(true);

                    MonitorRegistry.getInstance().onServerStatusChange(
                            serverInfo,
                            ServerStatus.OFFLINE
                    );

                    serverInfo.setServerStatus(ServerStatus.OFFLINE);
                });
    }
}