package it.bitrule.stray.server.player;

import cn.nukkit.Player;
import cn.nukkit.Server;
import it.bitrule.stray.common.server.queue.QueueInfo;
import it.bitrule.stray.common.server.queue.QueueSlot;
import it.bitrule.stray.common.utils.concurrency.Promise;
import lombok.Data;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import javax.annotation.Nullable;

@RequiredArgsConstructor @Data
public final class LocalPlayer {

    /**
     * The XUID of the player
     */
    private final @NonNull String xuid;
    /**
     * The name of the player
     */
    private final @NonNull String name;
    /**
     * The queue slot of the player
     */
    private @Nullable QueueSlot queueSlot;
    /**
     * The queue info promise of the player
     */
    private @Nullable Promise<QueueInfo> queueInfoPromise;

    public @Nullable Player toNukkitPlayer() {
        return Server.getInstance().getPlayerExact(this.name);
    }
}