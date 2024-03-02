package it.bitrule.stray.server.command;

import cn.nukkit.Player;
import cn.nukkit.command.Command;
import cn.nukkit.command.CommandSender;
import cn.nukkit.network.protocol.TransferPacket;
import cn.nukkit.utils.TextFormat;
import it.bitrule.stray.common.StrayAPI;
import it.bitrule.stray.common.registry.MonitorRegistry;
import it.bitrule.stray.common.server.ServerInfo;
import it.bitrule.stray.common.server.ServerStatus;
import lombok.NonNull;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

public final class LobbyCommand extends Command {

    public LobbyCommand(String name, String description) {
        super(name, description, "/lobby", new String[]{"hub", "leave"});
    }

    @Override
    public boolean execute(CommandSender sender, String commandLabel, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(TextFormat.RED + "You must be a player to use this command!");

            return true;
        }

        if (StrayAPI.getInstance().getServerGroup().equalsIgnoreCase("Lobbies")) {
            sender.sendMessage(TextFormat.RED + "You are already connected on this server!");

            return true;
        }

        ServerInfo lowestServerInfo = getLowestServer(StrayAPI.getInstance().getServerName(), ServerStatus.ONLINE);
        if (lowestServerInfo == null) {
            sender.sendMessage(TextFormat.RED + "There are no lobby servers available!");

            return true;
        }

        TransferPacket transferPacket = new TransferPacket();
        transferPacket.address = lowestServerInfo.getName();

        ((Player) sender).dataPacket(transferPacket);

        sender.sendMessage(TextFormat.GOLD + "Connecting you to an available lobby server...");

        return true;
    }

    /**
     * Gets the lowest server
     * @param except The server to exclude
     * @param available The server status
     * @return The lowest server
     */
    @Nullable
    private ServerInfo getLowestServer(@Nullable String except, @NonNull ServerStatus available) {
        ServerInfo lowestServerInfo = null;

        Set<ServerInfo> values = MonitorRegistry.getInstance().getServerInfoObjectCache().values();
        if (values.isEmpty()) return null;

        for (ServerInfo serverInfo : values) {
            if (!serverInfo.getGroup().equalsIgnoreCase("Lobbies")) continue;

            if (serverInfo.getServerStatus().ordinal() < available.ordinal()) continue;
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
}