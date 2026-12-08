package cn.cloudxmc.apiguard.ban;

import cn.cloudxmc.apiguard.device.DeviceAccessStore;
import cn.cloudxmc.apiguard.device.DeviceLogMessages;
import java.nio.file.Path;
import java.util.logging.Logger;

/** 由调度封装的单个异步周期调用；不持有或访问 Bukkit 实体。 */
public final class BanListSynchronizer implements AutoCloseable {
    private final Path file;
    private final DeviceAccessStore store;
    private final Logger logger;
    private final Runnable changed;
    private volatile boolean closed;
    private volatile boolean ready;
    private boolean warning;

    public BanListSynchronizer(Path file, DeviceAccessStore store, Logger logger, Runnable changed) {
        this.file = file; this.store = store; this.logger = logger; this.changed = changed;
    }

    public synchronized void poll() {
        if (closed) return;
        try {
            var snapshot = VanillaBanList.read(file, System.currentTimeMillis());
            if (closed) return;
            boolean updated = store.replaceVanillaBans(snapshot);
            boolean initial = !ready;
            ready = true;
            if (warning) logger.info(DeviceLogMessages.text("sync-recovered"));
            warning = false;
            if (!closed && (updated || initial)) changed.run();
        } catch (Exception failure) {
            if (!closed && !warning) logger.warning(DeviceLogMessages.text("sync-failed"));
            warning = true;
        }
    }

    public boolean ready() { return ready; }
    @Override public void close() { closed = true; }
}
