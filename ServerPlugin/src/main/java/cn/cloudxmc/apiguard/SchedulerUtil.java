package cn.cloudxmc.apiguard;

import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import java.util.concurrent.TimeUnit;

/** 统一封装 Bukkit / Folia 调度 API，业务代码不直接访问传统 BukkitScheduler。 */
final class SchedulerUtil {
    private static volatile boolean initialized;
    private static volatile boolean folia;

    private SchedulerUtil() {}

    static void initialize() {
        if (!initialized) {
            synchronized (SchedulerUtil.class) {
                if (!initialized) {
                    folia = detectFoliaOnce();
                    initialized = true;
                }
            }
        }
    }

    private static boolean detectFoliaOnce() {
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer", false, Bukkit.getServer().getClass().getClassLoader());
            return true;
        } catch (ClassNotFoundException ignored) {
            return false;
        }
    }

    static boolean owns(Entity entity) {
        return folia ? Bukkit.isOwnedByCurrentRegion(entity) : Bukkit.isPrimaryThread();
    }

    static GuardTask scheduleAtEntityLater(Plugin plugin, Entity entity, Runnable action, long ticks) {
        return scheduleAtEntityLater(plugin, entity, action, null, ticks);
    }

    static GuardTask scheduleAtEntityLater(Plugin plugin, Entity entity, Runnable action, Runnable retired, long ticks) {
        long delay = Math.max(1L, ticks);
        if (folia) {
            var task = entity.getScheduler().runDelayed(plugin, scheduled -> action.run(), retired, delay);
            // 实体已经退役时，Folia 返回 null，未创建定时任务。
            return task == null ? null : task::cancel;
        }
        BukkitTask task = Bukkit.getScheduler().runTaskLater(plugin, action, delay);
        return task::cancel;
    }

    static GuardTask scheduleAsyncRepeating(Plugin plugin, Runnable action, long seconds) {
        if (folia) {
            var task = Bukkit.getAsyncScheduler().runAtFixedRate(plugin, scheduled -> action.run(),
                    1L, Math.max(1L, seconds * 1000L), TimeUnit.MILLISECONDS);
            return task::cancel;
        }
        BukkitTask task = Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, action, 1L, Math.max(1L, seconds) * 20L);
        return task::cancel;
    }

    static GuardTask runGlobal(Plugin plugin, Runnable action) {
        if (folia) {
            var task = Bukkit.getGlobalRegionScheduler().run(plugin, scheduled -> action.run());
            return task::cancel;
        }
        BukkitTask task = Bukkit.getScheduler().runTask(plugin, action);
        return task::cancel;
    }

    static GuardTask runAsync(Plugin plugin, Runnable action) {
        if (folia) {
            var task = Bukkit.getAsyncScheduler().runNow(plugin, scheduled -> action.run());
            return task::cancel;
        }
        BukkitTask task = Bukkit.getScheduler().runTaskAsynchronously(plugin, action);
        return task::cancel;
    }

    static void cancelAll(Plugin plugin) {
        if (folia) {
            Bukkit.getGlobalRegionScheduler().cancelTasks(plugin);
            Bukkit.getAsyncScheduler().cancelTasks(plugin);
        } else Bukkit.getScheduler().cancelTasks(plugin);
    }
}
