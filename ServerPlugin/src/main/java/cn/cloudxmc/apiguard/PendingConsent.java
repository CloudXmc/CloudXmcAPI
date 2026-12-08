package cn.cloudxmc.apiguard;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

/** 不可变挑战快照；单调时钟使阅读时限不受服务器系统时间调整影响。 */
record PendingConsent(String nonce, long expiresAtNanos) {
    static PendingConsent create(long ticks) {
        return new PendingConsent(UUID.randomUUID().toString().replace("-", ""),
                System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(ticks * 50L));
    }
    boolean expired() { return System.nanoTime() - expiresAtNanos >= 0; }
}
