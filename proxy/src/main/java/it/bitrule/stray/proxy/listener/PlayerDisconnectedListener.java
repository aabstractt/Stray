package it.bitrule.stray.proxy.listener;

import dev.waterdog.waterdogpe.event.defaults.PlayerDisconnectedEvent;
import it.bitrule.stray.proxy.handler.Balancer;
import lombok.NonNull;

public final class PlayerDisconnectedListener {

    public static void onPlayerDisconnectedEvent(@NonNull PlayerDisconnectedEvent event) {
        Balancer.unlock(event.getPlayer());
    }
}