package it.bitrule.stray.server.command;

import cn.nukkit.Player;
import cn.nukkit.command.Command;
import cn.nukkit.command.CommandSender;
import cn.nukkit.utils.TextFormat;
import it.bitrule.stray.common.StrayAPI;
import it.bitrule.stray.common.protocol.RequestPlayerStatusPacket;
import it.bitrule.stray.common.server.queue.QueueSlot;
import it.bitrule.stray.server.StrayServer;
import it.bitrule.stray.server.player.LocalPlayer;

public final class LeaveQueueCommand extends Command {

    public LeaveQueueCommand(String name, String description) {
        super(name, description);
    }

    @Override
    public boolean execute(CommandSender sender, String commandLabel, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(TextFormat.RED + "You must be a player to use this command!");

            return true;
        }

        LocalPlayer localPlayer = StrayServer.getInstance()
                .getPlayerObjectCache()
                .findById(((Player) sender).getLoginChainData().getXUID())
                .orElse(null);
        if (localPlayer == null) {
            sender.sendMessage(TextFormat.RED + "An error occurred while leaving the queue!");

            return true;
        }

        QueueSlot queueSlot = localPlayer.getQueueSlot();
        if (queueSlot == null) {
            sender.sendMessage(TextFormat.RED + "You are not in any queue!");

            return true;
        }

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

        sender.sendMessage(TextFormat.GREEN + "You have left the queue for " + queueSlot.getServerName() + "!");

        localPlayer.setQueueSlot(null);
        localPlayer.setQueueInfoPromise(null);

        return true;
    }
}