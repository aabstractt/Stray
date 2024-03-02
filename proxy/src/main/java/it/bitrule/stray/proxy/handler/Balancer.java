package it.bitrule.stray.proxy.handler;

import dev.waterdog.waterdogpe.ProxyServer;
import dev.waterdog.waterdogpe.player.ProxiedPlayer;
import it.bitrule.stray.common.registry.MonitorRegistry;
import it.bitrule.stray.common.server.ServerInfo;
import it.bitrule.stray.common.server.ServerStatus;
import lombok.Data;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

@RequiredArgsConstructor @Data
public abstract class Balancer {

    private final static @NonNull Set<String> locked = new HashSet<>();

    private final @NonNull String defaultGroup;

    /**
     * Gets the lowest server
     * @param except The server to exclude
     * @param available The server status
     * @return The lowest server
     */
    protected @Nullable ServerInfo getLowestServer(@Nullable String except, @NonNull ServerStatus available) {
        ServerInfo lowestServerInfo = null;

        Set<ServerInfo> values = MonitorRegistry.getInstance().getServerInfoObjectCache().values();
        if (values.isEmpty()) return null;

        for (ServerInfo serverInfo : values) {
            if (!serverInfo.getGroup().equalsIgnoreCase(this.defaultGroup)) {
                System.out.println("no equals group");

                continue;
            }

            if (serverInfo.getServerStatus().ordinal() < available.ordinal()) {
                System.out.println("no available status");

                continue;
            }
            if (serverInfo.getCurrentPlayers() >= serverInfo.getMaxSlots()) continue;
            if (serverInfo.getName().equals(except)) continue;

            if (lowestServerInfo == null) {
                lowestServerInfo = serverInfo;

                continue;
            }

            if (serverInfo.getCurrentPlayers() > lowestServerInfo.getCurrentPlayers()) continue;

            lowestServerInfo = serverInfo;
        }

        return lowestServerInfo;
    }

    /**
     * Locks the player for 20 ticks
     * @param player The player to lock
     */
    public static void lock(@NonNull ProxiedPlayer player) {
        if (isLocked(player)) return;

        locked.add(player.getXuid());

        ProxyServer.getInstance().getScheduler().scheduleDelayed(() -> unlock(player), 20);
    }

    /**
     * Unlocks the player
     * @param proxiedPlayer The player to unlock
     */
    public static void unlock(@NonNull ProxiedPlayer proxiedPlayer) {
        locked.remove(proxiedPlayer.getXuid());
    }

    /**
     * Checks if the player is locked
     * @param player The player to check
     * @return True if the player is locked
     */
    public static boolean isLocked(@NonNull ProxiedPlayer player) {
        return locked.contains(player.getXuid());
    }
}