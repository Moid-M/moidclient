package com.moidclient.util;

import org.slf4j.Logger;

/**
 * Tick-safe logging: first failure logs immediately, repeats of the same
 * site collapse into one log per 10 s (with a suppressed-repeat count).
 *
 * Use for anything inside a per-tick callback - plain LOGGER.error there
 * would spam ~20 stack traces/second while the failure persists. Startup
 * one-shots don't need this; they can keep plain logging.
 */
public final class TickLog {
    private static final LogThrottle THROTTLE = new LogThrottle(10_000);

    private TickLog() {}

    public static void error(Logger log, String site, String msg, Throwable t) {
        long folded = THROTTLE.tryAcquire(site, System.currentTimeMillis());
        if (folded < 0) return;
        if (folded == 0) log.error(msg, t);
        else log.error("{} (suppressed {} identical failures since last log)", msg, folded, t);
    }

    public static void warn(Logger log, String site, String msg, Throwable t) {
        long folded = THROTTLE.tryAcquire(site, System.currentTimeMillis());
        if (folded < 0) return;
        if (folded == 0) log.warn(msg, t);
        else log.warn("{} (suppressed {} identical failures since last log)", msg, folded, t);
    }
}
