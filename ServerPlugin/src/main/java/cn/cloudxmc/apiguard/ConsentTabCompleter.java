package cn.cloudxmc.apiguard;

import java.util.List;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

/** 内部协议指令没有人工参数；不向玩家公开挑战或设备摘要。 */
final class ConsentTabCompleter implements TabCompleter {
    @Override public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return List.of();
    }
}
