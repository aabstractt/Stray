package it.bitrule.stray.server.listener;

import cn.nukkit.Player;
import cn.nukkit.event.EventHandler;
import cn.nukkit.event.Listener;
import cn.nukkit.event.player.PlayerJoinEvent;
import cn.nukkit.event.player.PlayerQuitEvent;
import it.bitrule.stray.common.utils.concurrency.ConcurrentObjectCache;
import it.bitrule.stray.common.utils.concurrency.ObjectCache;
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

    /**
     * Local player object cache
     */
    private final @NonNull ObjectCache<String, LocalPlayer> localPlayerObjectCache = new ConcurrentObjectCache<>();

    public EventListener(@NonNull Map<String, Object> defaultScoreboardLines) {
        this.defaultScoreboardLines = defaultScoreboardLines;

        TaskScheduler.getInstance().repeating(
                () -> {
                    if (scoreboardReplacer == null) return;

                    for (LocalPlayer localPlayer : this.localPlayerObjectCache.values()) {
                        localPlayer.update(scoreboardReplacer);
                    }
                },
                1
        );
    }

    @EventHandler
    public void onPlayerJoinEvent(@NonNull PlayerJoinEvent ev) {
        Player source = ev.getPlayer();

        if (scoreboardReplacer == null) return;

        LocalPlayer localPlayer = new LocalPlayer(source.getLoginChainData().getXUID(), source.getName());

        localPlayer.show(
                this.defaultScoreboardLines,
                StrayServer.getInstance().getConfig().getString("scoreboard.title")
        );
        localPlayer.update(scoreboardReplacer);

        this.localPlayerObjectCache.add(localPlayer.getXuid(), localPlayer);
    }

    @EventHandler
    public void onPlayerQuitEvent(@NonNull PlayerQuitEvent ev) {
        Player source = ev.getPlayer();

        LocalPlayer localPlayer = this.localPlayerObjectCache.remove(source.getLoginChainData().getXUID());
        if (localPlayer == null) return;

        localPlayer.hide();
    }
}