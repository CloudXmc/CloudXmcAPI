package cn.cloudxmc.apiguard.command;

import cn.cloudxmc.apiguard.detector.ClientDetectionManager;
import cn.cloudxmc.apiguard.device.DeviceAccessManager;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

public final class DetectionTabCompleter implements TabCompleter {
    private final ClientDetectionManager manager;
    private final DeviceAccessManager devices;
    public DetectionTabCompleter(ClientDetectionManager manager, DeviceAccessManager devices) { this.manager = manager; this.devices = devices; }
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> candidates = new ArrayList<>();
        if (args.length == 1) {
            if (sender.hasPermission("cloudxmcapi.detect")) candidates.add("check");
            if (sender.hasPermission("cloudxmcapi.deviceban")) candidates.addAll(List.of("deviceban", "deviceunban", "deviceforget"));
        }
        else if (args.length == 2 && "check".equalsIgnoreCase(args[0]) && sender.hasPermission("cloudxmcapi.detect")) candidates = manager.playerNames();
        else if (args.length == 2 && List.of("deviceban", "deviceunban", "deviceforget").contains(args[0].toLowerCase(Locale.ROOT))
                && sender.hasPermission("cloudxmcapi.deviceban")) candidates = devices.names();
        else return Collections.emptyList();
        String prefix = args[args.length - 1].toLowerCase(Locale.ROOT);
        List<String> result = new ArrayList<>();
        for (String value : candidates) if (value.toLowerCase(Locale.ROOT).startsWith(prefix)) result.add(value);
        result.sort(String.CASE_INSENSITIVE_ORDER);
        return result;
    }
}

