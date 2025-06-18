package it.bitrule.stray.server.event;

import cn.nukkit.Player;
import cn.nukkit.event.HandlerList;
import cn.nukkit.event.player.PlayerEvent;
import lombok.Getter;
import lombok.NonNull;
import org.jetbrains.annotations.Nullable;

public final class PlayerKillerEvent extends PlayerEvent {

    @Getter private final static @NonNull HandlerList handlers = new HandlerList();

    private @Nullable Player killer;

    public PlayerKillerEvent(@NonNull Player player) {
        this.player = player;
    }

    /**
     * Return the killer of the player
     * @return the killer of the player
     */
    public @Nullable Player getKiller() {
        return this.killer;
    }

    /**
     * Set the killer of the player
     * @param killer the killer of the player
     */
    public void setKiller(@Nullable Player killer) {
        this.killer = killer;
    }
}