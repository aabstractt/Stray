package it.bitrule.stray.server.event;

import cn.nukkit.Player;
import cn.nukkit.event.HandlerList;
import cn.nukkit.event.player.PlayerEvent;
import lombok.Getter;
import lombok.NonNull;

public final class PlayerKillsCounterEvent extends PlayerEvent {

    @Getter
    private final static @NonNull HandlerList handlers = new HandlerList();
    /**
     * The kills of the player
     */
    private int kills = 0;

    public PlayerKillsCounterEvent(@NonNull Player player) {
        this.player = player;
    }

    /**
     * Return the kills of the player
     *
     * @return the kills of the player
     */
    public int getKills() {
        return this.kills;
    }

    /**
     * Set the kills of the player
     *
     * @param kills the kills of the player
     */
    public void setKills(int kills) {
        this.kills = kills;
    }
}