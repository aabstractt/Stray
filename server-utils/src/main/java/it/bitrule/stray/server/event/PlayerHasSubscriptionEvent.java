package it.bitrule.stray.server.event;

import cn.nukkit.Player;
import cn.nukkit.event.HandlerList;
import cn.nukkit.event.player.PlayerEvent;
import lombok.Getter;
import lombok.NonNull;

public final class PlayerHasSubscriptionEvent extends PlayerEvent {

    @Getter private final static @NonNull HandlerList handlers = new HandlerList();

    private boolean subscription = false;

    public PlayerHasSubscriptionEvent(@NonNull Player player) {
        this.player = player;
    }

    /**
     * Return the subscription status of the player
     * @return true if the player has a subscription, false otherwise
     */
    public boolean hasSubscription() {
        return this.subscription;
    }

    /**
     * Set the subscription status of the player
     * @param subscription true if the player has a subscription, false otherwise
     */
    public void setSubscription(boolean subscription) {
        this.subscription = subscription;
    }
}