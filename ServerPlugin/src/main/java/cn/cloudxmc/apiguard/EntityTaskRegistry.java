package cn.cloudxmc.apiguard;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

/** 追踪跨区域的一次性踢出任务；实体退役、回调完成或插件停用均释放句柄。 */
final class EntityTaskRegistry implements AutoCloseable {
    private final Set<Registration> tasks = ConcurrentHashMap.newKeySet();
    private volatile boolean closed;

    boolean schedule(Plugin plugin, Entity entity, Runnable action) { return schedule(plugin, entity, action, () -> {}); }

    boolean schedule(Plugin plugin, Entity entity, Runnable action, Runnable retired) {
        if (closed) return false;
        Registration registration = new Registration();
        tasks.add(registration);
        if (closed) { registration.cancel(); return false; }
        try {
            GuardTask handle = SchedulerUtil.scheduleAtEntityLater(plugin, entity, () -> {
                try { if (!closed) action.run(); }
                finally { registration.finish(); }
            }, () -> { registration.finish(); retired.run(); }, 1L);
            registration.attach(handle);
            return handle != null;
        } catch (RuntimeException failure) { registration.finish(); throw failure; }
    }

    @Override public void close() {
        closed = true;
        for (Registration registration : tasks) registration.cancel();
        tasks.clear();
    }

    private final class Registration {
        private GuardTask handle;
        private boolean finished;
        synchronized void attach(GuardTask task) {
            handle = task;
            if (task == null) finish();
            else if (finished || closed) cancel();
        }
        synchronized void finish() { finished = true; handle = null; tasks.remove(this); }
        synchronized void cancel() {
            GuardTask task = handle;
            finish();
            if (task != null) task.cancel();
        }
    }
}
