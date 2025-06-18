package it.bitrule.stray.server.listener.handler;

import cn.nukkit.Player;
import cn.nukkit.Server;
import cn.nukkit.network.protocol.TransferPacket;
import cn.nukkit.utils.TextFormat;
import dev.aabstractt.winker.account.Account;
import dev.aabstractt.winker.manager.AccountManager;
import dev.aabstractt.winker.permissible.Group;
import it.bitrule.stray.common.StrayAPI;
import it.bitrule.stray.common.protocol.ResponsePlayerStatusPacket;
import it.bitrule.stray.common.protocol.SingleServerClosedPacket;
import it.bitrule.stray.common.protocol.handler.InboundHandler;
import it.bitrule.stray.common.server.queue.QueueInfo;
import it.bitrule.stray.common.server.queue.QueueSlot;
import it.bitrule.stray.common.utils.concurrency.Promise;
import it.bitrule.stray.server.StrayServer;
import it.bitrule.stray.server.player.LocalPlayer;
import lombok.NonNull;

import javax.annotation.Nullable;
import java.util.Objects;

public final class ServerPacketHandler {

    @InboundHandler
    public void onSingleServerClosedPacket(@NonNull SingleServerClosedPacket packet) {
        if (packet.isServerSide()) return;

        String serverName = packet.getServerName();
        if (serverName == null) return;
        if (!Objects.equals(serverName, StrayAPI.getInstance().getServerName())) return;

        if (StrayServer.getInstance().isPendingShutdown()) {
            System.exit(0);

            return;
        }

        Server.getInstance().forceShutdown();
    }

    @InboundHandler
    public void handleResponsePlayerStatusPacket(@NonNull ResponsePlayerStatusPacket packet) {
        if (packet.getXuid() == null || packet.getDisplayName() == null) {
            throw new IllegalStateException("PlayerStatusUpdatePacket is not fully initialized!");
        }
        LocalPlayer localPlayer = StrayServer.getInstance()
                .getPlayerObjectCache()
                .findById(packet.getXuid())
                .orElse(null);
        if (localPlayer == null) return;

        QueueInfo queueInfo = new QueueInfo(
                packet.getPosition(),
                packet.getSize(),
                packet.getOnlinePlayers(),
                packet.getMaxPlayers(),
                packet.getDisplayName()
        );

        if (packet.isRequested()) {
            Promise<QueueInfo> promise = localPlayer.getQueueInfoPromise();
            if (promise == null) return;

            promise.complete(queueInfo);

            return;
        }

        if (packet.getPosition() == -1) {
            localPlayer.setQueueSlot(null);
            localPlayer.setQueueInfoPromise(null);

            return;
        }

        QueueSlot queueSlot = localPlayer.getQueueSlot();
        if (queueSlot == null) return;

        queueSlot.setSlot(packet.getPosition());

        Player player = Server.getInstance().getPlayerExact(localPlayer.getName());
        if (player == null || !player.isOnline()) return;

        if (queueSlot.getSlot() > 0) {
            player.sendMessage(TextFormat.colorize(wrapMessage(localPlayer.getXuid(), queueInfo)));

            return;
        }

        player.sendMessage(TextFormat.YELLOW + TextFormat.BOLD.toString() + "QUEUE " + TextFormat.DARK_GRAY + "» " + TextFormat.RESET + TextFormat.GRAY + "Sending you to " + TextFormat.WHITE + queueSlot.getServerName() + TextFormat.GRAY + "...");

        localPlayer.setQueueSlot(null);

        Server.getInstance().getScheduler().scheduleTask(
                () -> {
                    TransferPacket transferPacket = new TransferPacket();
                    transferPacket.address = queueSlot.getServerName();

                    System.out.println("Transfering to " + transferPacket.address);

                    player.dataPacket(transferPacket);
                }
        );
    }

    public static @NonNull String wrapMessage(@NonNull String xuid, @NonNull QueueInfo queueInfo) {
        String message = "&e&lQueue Reminder&r\n&e\n";
        String groupPrefix = getPlayerGroupPrefix(xuid);

        int position = queueInfo.getPosition();

        int diff = queueInfo.getSize() - position;
        if (diff > 0 && groupPrefix != null && position > 0) {
            message += "&7Your " + groupPrefix + "&r&7 rank has placed you in front of " + diff + " players.\n";
        }

        if (position == 0) position = 1;

        message += "&8&l»&r&f Queue: &e" + queueInfo.getDisplayName() + "\n&8&l»&r&f Position: &e#" + position + "/" + queueInfo.getSize() + "\n&c";

        return message;
    }

    public static @Nullable String getPlayerGroupPrefix(@NonNull String xuid) {
        Account account = AccountManager.getInstance().find(xuid);
        if (account == null) return null;

        Group highestGroup = account.getHighestGroup();
        if (highestGroup.getName().equalsIgnoreCase("default")) return null;

        return highestGroup.getDisplayName();
    }

    /**
     * Get the player group priority
     * @param xuid the player xuid
     * @return the player group priority
     */
    public static int getPlayerGroupPriority(@NonNull String xuid) {
        Account account = AccountManager.getInstance().find(xuid);
        if (account == null) return 1;

        return account.getHighestGroup().getPriority();
    }
}