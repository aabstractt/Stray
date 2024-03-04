package it.bitrule.stray.proxy.handler.protocol;

import it.bitrule.stray.common.StrayAPI;
import it.bitrule.stray.common.protocol.RequestPlayerStatusPacket;
import it.bitrule.stray.common.protocol.handler.InboundHandler;
import it.bitrule.stray.common.registry.MonitorRegistry;
import it.bitrule.stray.common.server.ServerInfo;
import it.bitrule.stray.common.server.queue.QueueSlot;
import it.bitrule.stray.common.utils.concurrency.Promise;
import lombok.NonNull;

public final class QueuePacketHandler {

    @InboundHandler
    public void handleRequestPlayerStatusPacket(@NonNull RequestPlayerStatusPacket packet) {
        if (packet.getXuid() == null || packet.getName() == null || packet.getServerName() == null || packet.getProxyName() == null) {
            throw new IllegalStateException("RequestPlayerStatusPacket is not fully initialized!");
        }

        if (!packet.getProxyName().equalsIgnoreCase(StrayAPI.getInstance().getServerName())) return;

        ServerInfo serverInfo = MonitorRegistry.getInstance()
                .getServerInfoObjectCache()
                .findById(packet.getServerName().toLowerCase())
                .orElse(null);
        if (serverInfo == null) return;

        if (packet.getPriority() == -1) {
            serverInfo.getQueueSlots().removeIf(queueSlot -> queueSlot.getXuid().equals(packet.getXuid()));
        } else {
            serverInfo.getQueueSlots().add(new QueueSlot(
                    packet.getXuid(),
                    packet.getName(),
                    packet.getServerName(),
                    packet.getSinceJoined(),
                    packet.getPriority()
            ));
        }

        Promise.runAsync(() -> serverInfo.refreshPositions(packet.getXuid(), false));
    }
}