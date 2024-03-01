package it.bitrule.stray.server.listener.handler;

import cn.nukkit.Server;
import it.bitrule.stray.common.StrayAPI;
import it.bitrule.stray.common.protocol.SingleServerClosedPacket;
import it.bitrule.stray.common.protocol.handler.InboundHandler;
import it.bitrule.stray.server.StrayServer;
import lombok.NonNull;

import java.util.Objects;

public final class ServerPacketHandler {

    @InboundHandler
    public void onSingleServerClosedPacket(@NonNull SingleServerClosedPacket packet) {
        if (packet.isServerSide()) return;

        String serverName = packet.getServerName();
        if (serverName == null) return;
        if (!Objects.equals(serverName, StrayAPI.getInstance().getServerName())) return;

        if (StrayServer.getInstance().isPendingShutdown()) {
            System.exit(0);

            return;
        }

        Server.getInstance().forceShutdown();
    }
}