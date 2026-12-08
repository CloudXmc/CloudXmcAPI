package cn.cloudxmc.apiguard.command;

import cn.cloudxmc.apiguard.detector.ClientDetectionManager;
import cn.cloudxmc.apiguard.detector.DetectionMessages;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public final class DetectionCommand implements CommandExecutor {
    private final ClientDetectionManager manager;
    private final DetectionMessages messages;
    public DetectionCommand(ClientDetectionManager manager, DetectionMessages messages) {
        this.manager = manager;
        this.messages = messages;
    }
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!CommandAccess.allowed(sender, messages)) return true;
        if (args.length < 1 || args.length > 2 || !"check".equalsIgnoreCase(args[0])) {
            sender.sendMessage(messages.component("usage"));
            return true;
        }
        String name = args.length == 2 ? args[1] : CommandAccess.selfName(sender);
        if (name == null) sender.sendMessage(messages.component("console-needs-player"));
        else manager.show(sender, name);
        return true;
    }
}

