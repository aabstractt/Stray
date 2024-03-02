package it.bitrule.stray.server.listener;

import cn.nukkit.Player;
import cn.nukkit.event.EventHandler;
import cn.nukkit.event.Listener;
import cn.nukkit.event.player.PlayerJoinEvent;
import cn.nukkit.event.player.PlayerQuitEvent;
import it.bitrule.stray.common.StrayAPI;
import it.bitrule.stray.common.protocol.RequestPlayerStatusPacket;
import it.bitrule.stray.common.server.queue.QueueSlot;
import it.bitrule.stray.common.utils.scheduler.TaskScheduler;
import it.bitrule.stray.server.StrayServer;
import it.bitrule.stray.server.player.LocalPlayer;
import lombok.NonNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.function.BiFunction;

public final class EventListener implements Listener {

    /**
     * Default scoreboard lines
     */
    private final @NonNull Map<String, Object> defaultScoreboardLines;
    /**
     * Scoreboard replacer
     */
    public static @Nullable BiFunction<Player, String, String> scoreboardReplacer = null;

    public EventListener(@NonNull Map<String, Object> defaultScoreboardLines) {
        this.defaultScoreboardLines = defaultScoreboardLines;

        TaskScheduler.getInstance().repeating(
                () -> {
                    if (scoreboardReplacer == null) return;

                    for (LocalPlayer localPlayer : StrayServer.getInstance().getPlayerObjectCache().values()) {
                        localPlayer.update(scoreboardReplacer);
                    }
                },
                1
        );
    }

    @EventHandler
    public void onPlayerJoinEvent(@NonNull PlayerJoinEvent ev) {
        Player source = ev.getPlayer();

        LocalPlayer localPlayer = new LocalPlayer(source.getLoginChainData().getXUID(), source.getName());

        if (scoreboardReplacer != null) {
            localPlayer.show(
                    this.defaultScoreboardLines,
                    StrayServer.getInstance().getConfig().getString("scoreboard.title")
            );
            localPlayer.update(scoreboardReplacer);
        }

        StrayServer.getInstance()
                .getPlayerObjectCache()
                .add(localPlayer.getXuid(), localPlayer);
    }

    @EventHandler
    public void onPlayerQuitEvent(@NonNull PlayerQuitEvent ev) {
        Player source = ev.getPlayer();

        LocalPlayer localPlayer = StrayServer.getInstance()
                .getPlayerObjectCache()
                .remove(source.getLoginChainData().getXUID());
        if (localPlayer == null) return;

        localPlayer.hide();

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