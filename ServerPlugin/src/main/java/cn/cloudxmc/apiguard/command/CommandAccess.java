package cn.cloudxmc.apiguard.command;

import cn.cloudxmc.apiguard.detector.DetectionMessages;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** 权限与玩家/控制台判断统一封装。 */
final class CommandAccess {
    private CommandAccess() {}
    static boolean allowed(CommandSender sender, DetectionMessages messages) {
        return allowed(sender, messages, "cloudxmcapi.detect");
    }
    static boolean allowed(CommandSender sender, DetectionMessages messages, String permission) {
        if (sender.hasPermission(permission)) return true;
        sender.sendMessage(messages.component("no-permission"));
        return false;
    }
    static String selfName(CommandSender sender) {
        return sender instanceof Player player ? player.getName() : null;
    }
}

