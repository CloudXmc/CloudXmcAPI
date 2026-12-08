package cn.cloudxmc.apiguard.command;

import java.util.Locale;
import cn.cloudxmc.apiguard.device.DeviceAccessManager;
import cn.cloudxmc.apiguard.detector.DetectionMessages;
import org.bukkit.command.*;

public final class AccessRootCommand implements CommandExecutor {
    private final DetectionCommand check;
    private final DeviceAccessManager devices;
    private final DetectionMessages messages;
    private final Runnable kickLinked;
    public AccessRootCommand(DetectionCommand check, DeviceAccessManager devices, DetectionMessages messages, Runnable kickLinked) {
        this.check=check; this.devices=devices; this.messages=messages; this.kickLinked=kickLinked;
    }
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if(args.length==0 || "check".equalsIgnoreCase(args[0])) return check.onCommand(sender,command,label,args);
        if(!CommandAccess.allowed(sender,messages,"cloudxmcapi.deviceban")) return true;
        String operation=args[0].toLowerCase(Locale.ROOT);
        if(!java.util.Set.of("deviceban","deviceunban","deviceforget").contains(operation) || args.length<2
                || (args.length>2 && !"deviceban".equals(operation))) {
            sender.sendMessage(messages.component("device-usage"));return true;
        }
        String reason=args.length>2 ? String.join(" ",java.util.Arrays.copyOfRange(args,2,args.length)) : "admin";
        if(reason.length()>128) reason=reason.substring(0,128);
        devices.manage(sender,operation,args[1],reason);
        if("deviceban".equals(operation)) kickLinked.run();
        return true;
    }
}

