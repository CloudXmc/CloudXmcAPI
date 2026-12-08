package cn.cloudxmc.apiguard;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

final class JoinListener implements Listener {
    private final CloudXmcAPIGuardPlugin plugin;

    JoinListener(CloudXmcAPIGuardPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        plugin.beginCheck(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.playerLeft(event.getPlayer().getUniqueId());
    }
}
