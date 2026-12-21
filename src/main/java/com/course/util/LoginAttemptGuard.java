package com.course.util;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 登录失败锁定：按账号维度计数（企业后台常见做法），不按 session。
 * <p>
 * 1. 同一账号连续输错密码达到阈值后锁定；换浏览器、清 Cookie 都无法绕过；
 * 2. 验证码错误、字段为空不计数（不是账号安全问题）；登录成功立即清零；
 * 3. 条目惰性清理，长期运行不会无限增长；
 * 4. 管理员重置密码时调用 {@link #clear(String)} 可立即解除锁定。
 */
public final class LoginAttemptGuard {

    private static final LoginAttemptGuard INSTANCE = new LoginAttemptGuard();

    /** 锁定结束后保留一小时；未锁定的失败记录超过 24 小时也会被清理 */
    private static final long EVICT_AFTER_LOCK_MS = 60L * 60L * 1000L;
    private static final long EVICT_IDLE_MS = 24L * 60L * 60L * 1000L;

    private final ConcurrentHashMap<String, Attempt> attempts = new ConcurrentHashMap<String, Attempt>();

    private LoginAttemptGuard() {
    }

    public static LoginAttemptGuard get() {
        return INSTANCE;
    }

    /** 返回账号剩余锁定秒数，0 表示未锁定 */
    public long remainingLockSeconds(String username) {
        if (username == null || username.isEmpty()) {
            return 0L;
        }
        evictExpired();
        Attempt a = attempts.get(username);
        if (a == null || a.lockUntil <= System.currentTimeMillis()) {
            return 0L;
        }
        return (a.lockUntil - System.currentTimeMillis()) / 1000 + 1;
    }

    /** 记录一次密码失败，返回累计失败次数；达到阈值时设置锁定截止时间 */
    public int recordFailure(String username, int maxFails, long lockMillis) {
        final long now = System.currentTimeMillis();
        Attempt a = attempts.computeIfAbsent(username, k -> new Attempt());
        synchronized (a) {
            a.lastAttempt = now;
            if (a.lockUntil > now) {
                return a.count;
            }
            if (a.lockUntil > 0) {
                // 上次锁定已过期，重新开始计数
                a.count = 0;
                a.lockUntil = 0;
            }
            a.count++;
            if (a.count >= maxFails) {
                a.lockUntil = now + lockMillis;
            }
            return a.count;
        }
    }

    /** 登录成功或管理员重置密码后清除失败记录 */
    public void clear(String username) {
        if (username != null) {
            attempts.remove(username);
        }
    }

    private void evictExpired() {
        if (attempts.size() < 200) {
            return;
        }
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<String, Attempt>> it = attempts.entrySet().iterator();
        while (it.hasNext()) {
            Attempt a = it.next().getValue();
            boolean lockExpired = a.lockUntil > 0 && a.lockUntil + EVICT_AFTER_LOCK_MS < now;
            boolean idleExpired = a.lastAttempt + EVICT_IDLE_MS < now;
            if (lockExpired || idleExpired) {
                it.remove();
            }
        }
    }

    private static class Attempt {
        private int count;
        private long lockUntil;
        private long lastAttempt;
    }
}
