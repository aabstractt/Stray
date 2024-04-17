package it.bitrule.stray.server.command;

import cn.nukkit.Player;
import cn.nukkit.block.Block;
import cn.nukkit.command.Command;
import cn.nukkit.command.CommandSender;
import cn.nukkit.level.Position;
import cn.nukkit.utils.TextFormat;
import it.bitrule.stray.common.utils.JavaUtils;

public final class UpCommand extends Command {

    public UpCommand(String name, String description) {
        super(name, description);
    }

    @Override
    public boolean execute(CommandSender sender, String commandLabel, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(TextFormat.RED + "This command can only be used in-game");

            return true;
        }

        if (!sender.hasPermission("stray.command.up")) {
            sender.sendMessage(TextFormat.RED + "You don't have permission to use this command");

            return true;
        }

        if (args.length < 1) {
            sender.sendMessage(TextFormat.RED + "Usage: /up <number>");

            return true;
        }

        Integer number = JavaUtils.parseNumeric(args[0]);
        if (number == null) {
            sender.sendMessage(TextFormat.RED + "Invalid value");

            return true;
        }

        Position position = ((Player) sender).getPosition().add(0, number, 0);
        position.getLevel().setBlock(position, Block.get(Block.GLASS));

        ((Player) sender).teleport(position.add(0, 1, 0));

        return true;
    }
}