package it.bitrule.stray.server.listener;

import cn.nukkit.Player;
import cn.nukkit.event.EventHandler;
import cn.nukkit.event.Listener;
import cn.nukkit.event.player.PlayerJoinEvent;
import cn.nukkit.event.player.PlayerQuitEvent;
import it.bitrule.stray.common.StrayAPI;
import it.bitrule.stray.common.protocol.RequestPlayerStatusPacket;
import it.bitrule.stray.common.server.queue.QueueSlot;
import it.bitrule.stray.server.ScoreboardManager;
import it.bitrule.stray.server.StrayServer;
import it.bitrule.stray.server.player.LocalPlayer;
import lombok.NonNull;


public final class EventListener implements Listener {

    @EventHandler
    public void onPlayerJoinEvent(@NonNull PlayerJoinEvent ev) {
        Player source = ev.getPlayer();

        String sourceXUID = source.getLoginChainData().getXUID();
        if (sourceXUID.isBlank()) {
            throw new IllegalStateException("The player XUID is blank");
        }

        ScoreboardManager.getInstance().show(source);

        StrayServer.getInstance()
                .getPlayerObjectCache()
                .add(sourceXUID, new LocalPlayer(sourceXUID, source.getName()));
    }

    @EventHandler
    public void onPlayerQuitEvent(@NonNull PlayerQuitEvent ev) {
        Player source = ev.getPlayer();
        ScoreboardManager.getInstance().hide(source);

        LocalPlayer localPlayer = StrayServer.getInstance()
                .getPlayerObjectCache()
                .remove(source.getLoginChainData().getXUID());
        if (localPlayer == null) return;

        QueueSlot queueSlot = localPlayer.getQueueSlot();
        if (queueSlot == null) return;

        StrayAPI.getPublisherRepository().publish(
                RequestPlayerStatusPacket.create(
                        queueSlot.getXuid(),
                        queueSlot.getName(),
                        queueSlot.getServerName(),
                        "bungeecord01",
                        -1,
                        -1
                ),
                true
        );
    }
}