package com.moidclient.util;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Headless tests for the tick-log throttle: first call logs, repeats are
 * suppressed inside the window, and the window re-opens afterwards.
 */
public class LogThrottleTest {

    private static final long WINDOW = 10_000;

    @Test
    public void firstCallAlwaysLogs() {
        LogThrottle t = new LogThrottle(WINDOW);
        assertEquals(0, t.tryAcquire("site", 1_000_000));
    }

    @Test
    public void repeatsInsideWindowAreSuppressedAndCounted() {
        LogThrottle t = new LogThrottle(WINDOW);
        long t0 = 1_000_000;
        assertEquals(0, t.tryAcquire("site", t0));
        // 20 ticks of the same failure inside the window: all suppressed.
        for (int i = 1; i <= 20; i++) {
            assertEquals("tick " + i, -1, t.tryAcquire("site", t0 + i * 50));
        }
        // Window expired: logs again and reports how many were folded in.
        assertEquals(20, t.tryAcquire("site", t0 + WINDOW + 1));
    }

    @Test
    public void sitesAreIndependent() {
        LogThrottle t = new LogThrottle(WINDOW);
        long t0 = 2_000_000;
        assertEquals(0, t.tryAcquire("zoom-tick", t0));
        assertEquals("a broken site must not silence another one",
                0, t.tryAcquire("freelook-tick", t0));
        assertEquals(-1, t.tryAcquire("zoom-tick", t0 + 100));
    }

    @Test
    public void windowReopensAfterInterval() {
        LogThrottle t = new LogThrottle(WINDOW);
        long t0 = 3_000_000;
        assertEquals(0, t.tryAcquire("site", t0));
        assertEquals(-1, t.tryAcquire("site", t0 + WINDOW - 1));
        assertEquals("one repeat folded", 1, t.tryAcquire("site", t0 + WINDOW));
        assertTrue(t.tryAcquire("site", t0 + WINDOW + 50) == -1);
    }
}
