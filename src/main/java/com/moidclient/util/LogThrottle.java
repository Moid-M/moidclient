package com.moidclient.util;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Fixed-interval log throttle for sites that fire on every game tick (20 Hz).
 *
 * A persistent failure in a tick handler would otherwise write ~20 identical
 * stack traces per second, drowning every other log line. The first
 * occurrence logs immediately; repeats are folded into one log per interval
 * with a count of what was suppressed.
 *
 * Pure logic (no slf4j) so it can be unit-tested headless; see TickLog for
 * the slf4j-facing wrapper.
 */
public final class LogThrottle {
    private final long intervalMs;
    private final ConcurrentHashMap<String, long[]> sites = new ConcurrentHashMap<>();

    public LogThrottle(long intervalMs) {
        this.intervalMs = intervalMs;
    }

    /**
     * @param site   stable key for the log site (e.g. "zoom-tick")
     * @param nowMs  current time, injected for tests
     * @return -1 when this occurrence must be suppressed; otherwise the number
     *         of suppressed repeats folded into this log (0 = first ever call)
     */
    public long tryAcquire(String site, long nowMs) {
        // slot[0] = last log time (epoch-ish start so the first call always logs),
        // slot[1] = suppressed count since then.
        long[] slot = sites.computeIfAbsent(site, k -> new long[]{Long.MIN_VALUE / 2, 0});
        synchronized (slot) {
            if (nowMs - slot[0] < intervalMs) {
                slot[1]++;
                return -1;
            }
            long folded = slot[1];
            slot[0] = nowMs;
            slot[1] = 0;
            return folded;
        }
    }
}
