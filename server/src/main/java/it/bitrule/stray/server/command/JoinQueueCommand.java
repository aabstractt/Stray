package it.bitrule.stray.server.command;

import cn.nukkit.Player;
import cn.nukkit.Server;
import cn.nukkit.command.Command;
import cn.nukkit.command.CommandSender;
import cn.nukkit.utils.TextFormat;
import it.bitrule.stray.common.StrayAPI;
import it.bitrule.stray.common.protocol.RequestPlayerStatusPacket;
import it.bitrule.stray.common.registry.MonitorRegistry;
import it.bitrule.stray.common.server.ServerInfo;
import it.bitrule.stray.common.server.queue.QueueInfo;
import it.bitrule.stray.common.server.queue.QueueSlot;
import it.bitrule.stray.common.utils.concurrency.Promise;
import it.bitrule.stray.server.StrayServer;
import it.bitrule.stray.server.listener.handler.ServerPacketHandler;
import it.bitrule.stray.server.player.LocalPlayer;

public final class JoinQueueCommand extends Command {

    public JoinQueueCommand(String name, String description) {
        super(name, description);
    }

    @Override
    public boolean execute(CommandSender sender, String commandLabel, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(TextFormat.RED + "You must be a player to use this command!");

            return true;
        }

        if (args.length == 0) {
            sender.sendMessage(TextFormat.RED + "Usage: /joinqueue <server>");

            return true;
        }

        ServerInfo serverInfo = MonitorRegistry.getInstance()
                .getServerInfoObjectCache()
                .findById(args[0].toLowerCase())
                .orElse(null);
        if (serverInfo == null) {
            sender.sendMessage(TextFormat.RED + "The server " + args[0] + " does not exist!");

            return true;
        }

        if (serverInfo.getGroup().equalsIgnoreCase("Lobbies")) {
            sender.sendMessage(TextFormat.RED + "You cannot join the queue for a lobby server!");

            return true;
        }

        if (serverInfo.getName().equalsIgnoreCase(StrayAPI.getInstance().getServerName())) {
            sender.sendMessage(TextFormat.RED + "You are already on the server " + serverInfo.getName() + "!");

            return true;
        }

        LocalPlayer localPlayer = StrayServer.getInstance()
                .getPlayerObjectCache()
                .findById(((Player) sender).getLoginChainData().getXUID())
                .orElse(null);
        if (localPlayer == null) {
            sender.sendMessage(TextFormat.RED + "An error occurred while joining the queue for " + args[0] + "!");

            return true;
        }

        QueueSlot queueSlot = localPlayer.getQueueSlot();
        if (queueSlot != null) {
            sender.sendMessage(TextFormat.RED + "You are already in the queue for " + queueSlot.getServerName() + "!");

            return true;
        }

        long now = System.currentTimeMillis();
        int priority = ServerPacketHandler.getPlayerGroupPriority(((Player) sender).getLoginChainData().getXUID());

        localPlayer.setQueueSlot(new QueueSlot(
                ((Player) sender).getLoginChainData().getXUID(),
                sender.getName(),
                serverInfo.getName(),
                now,
                priority
        ));

        Promise<QueueInfo> promise = new Promise<>();
        promise.whenComplete((queueInfo, throwable) -> {
            if (throwable != null || queueInfo == null) {
                sender.sendMessage(TextFormat.RED + "An error occurred while joining the queue for " + serverInfo.getName() + "!");

                return;
            }

            QueueSlot newQueueSlot = localPlayer.getQueueSlot();
            if (newQueueSlot == null) return;

            newQueueSlot.setSlot(queueInfo.getPosition());

            String message = "&e&lQUEUE &8&l»&r &7You have joined the queue for &f" + serverInfo.getName() + "&7!\n";
            message += ServerPacketHandler.wrapMessage(((Player) sender).getLoginChainData().getXUID(), queueInfo);

            sender.sendMessage(TextFormat.colorize(message));

            localPlayer.setQueueInfoPromise(null);
        });

        localPlayer.setQueueInfoPromise(promise);

        StrayAPI.getPublisherRepository().publish(
                RequestPlayerStatusPacket.create(
                        ((Player) sender).getLoginChainData().getXUID(),
                        sender.getName(),
                        serverInfo.getName(),
                        "bungeecord01",
                        now,
                        priority
                ),
                true
        );

        Server.getInstance().getScheduler().scheduleDelayedTask(
                StrayServer.getInstance(),
                () -> {
                    if (promise.isDone()) return;

                    promise.completeExceptionally(new IllegalStateException("The request has timed out!"));

                    localPlayer.setQueueSlot(null);
                    localPlayer.setQueueInfoPromise(null);
                },
                30
        );

        return true;
    }
}