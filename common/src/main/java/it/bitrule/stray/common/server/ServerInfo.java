package it.bitrule.stray.common.server;

import it.bitrule.stray.common.StrayAPI;
import it.bitrule.stray.common.protocol.ResponsePlayerStatusPacket;
import it.bitrule.stray.common.protocol.ServerQueueUpdatePacket;
import it.bitrule.stray.common.server.queue.QueueSlot;
import lombok.Data;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@RequiredArgsConstructor @Data
public final class ServerInfo {

    private final @NonNull String name;
    private final @NonNull String group;

    private @NonNull ServerStatus serverStatus = ServerStatus.OFFLINE;

    private long lastHandshakeUpdate = 0L;
    private long lastShutdownUpdate = 0L;
    private long lastUpdate = 0L;
    private long startedAt = 0L;

    private int currentPlayers = 0;
    private int queuedPlayers = 0;
    private int maxSlots = 20;

    private boolean manuallyClosed = false;
    private boolean forceClosed = true;

    private final @NonNull List<QueueSlot> queueSlots = new LinkedList<>();

    /**
     * Refreshes the positions of the players in the queue
     * @param sourceXuid The source XUID
     */
    public void refreshPositions(@Nullable String sourceXuid) {
        AtomicInteger slotCounter = new AtomicInteger(1);

        String serverDisplayName = getDisplayName(this.name, this.serverStatus);
        int size = this.queueSlots.size();

        this.queueSlots.stream()
                .sorted(Comparator.comparingInt(QueueSlot::getPriority)
                        .thenComparing(QueueSlot::getSinceJoined)
                        .reversed()
                )
                .forEach(queueSlot -> {
                    if (queueSlot.getSlot() != 0) {
                        queueSlot.setSlot(slotCounter.getAndIncrement());
                    }

                    StrayAPI.getPublisherRepository().publish(
                            ResponsePlayerStatusPacket.create(
                                    queueSlot.getXuid(),
                                    serverDisplayName,
                                    queueSlot.getSlot(),
                                    size,
                                    this.currentPlayers,
                                    this.maxSlots,
                                    sourceXuid != null && sourceXuid.equals(queueSlot.getXuid())
                            ),
                            false
                    );
                });

        StrayAPI.getPublisherRepository().publish(
                ServerQueueUpdatePacket.create(
                        this.name,
                        (int) this.queueSlots.stream()
                                .filter(queueSlot -> queueSlot.getSlot() != 0)
                                .count()
                ),
                false
        );
    }

    /**
     * Polls the queue
     */
    public void poll() {
        if (!this.serverStatus.equals(ServerStatus.ONLINE)) return;

        QueueSlot queueSlot = this.queueSlots.stream().max(Comparator.comparingInt(QueueSlot::getPriority)
                .thenComparing(QueueSlot::getSinceJoined)).orElse(null);

        if (queueSlot == null) return;
        if (System.currentTimeMillis() - queueSlot.getSinceJoined() < 1500L) return;

        queueSlot.setSlot(0);

        this.refreshPositions(null);

        this.queueSlots.remove(queueSlot);
    }

    /**
     * Wraps the message
     * @return The wrapped message
     */
    public static @NonNull String getDisplayName(@NonNull String serverName, @NonNull ServerStatus serverStatus) {
        return serverName + switch (serverStatus) {
            case MAINTENANCE -> " &c(Whitelisted)";
            case OFFLINE -> " &c(Offline)";
            default -> "";
        };
    }
}