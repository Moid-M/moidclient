package com.moidclient.server;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/**
 * Headless tests for the dashboard access-key checks - the CSRF/DNS-rebinding
 * gate. Drives the pure allows(String,String,String,int) decision directly,
 * no Javalin or sockets involved.
 */
public class LocalAuthTest {

    private static final int PORT = 18423;
    private static final String KEY = "0123456789abcdef0123456789abcdef";
    private static final LocalAuth auth = new LocalAuth(KEY);

    private static boolean allows(String key, String host, String origin) {
        return auth.allows(key, host, origin, PORT);
    }

    @Test
    public void validRequestFromDashboardIsAllowed() {
        assertTrue(allows(KEY, "localhost:" + PORT, "http://localhost:" + PORT));
        // Non-browser clients (curl) send no Origin at all - the key is enough.
        assertTrue(allows(KEY, "localhost:" + PORT, null));
        assertTrue(allows(KEY, "127.0.0.1", ""));
    }

    @Test
    public void missingOrWrongKeyIsRejected() {
        assertFalse("absent key", allows(null, "localhost:" + PORT, null));
        assertFalse("empty key", allows("", "localhost:" + PORT, null));
        assertFalse("wrong key", allows("deadbeefdeadbeefdeadbeefdeadbeef", "localhost:" + PORT, null));
        assertFalse("truncated key", allows(KEY.substring(0, 31), "localhost:" + PORT, null));
    }

    @Test
    public void goodKeyAloneIsNotEnough() {
        // DNS rebinding: victim page runs on attacker.example pointing at 127.0.0.1
        assertFalse("rebound host", allows(KEY, "attacker.example:" + PORT, null));
        assertFalse("rebound host, no port", allows(KEY, "attacker.example", null));
        assertFalse("other local port", allows(KEY, "localhost:9999", null));
        // Cross-site page that somehow learned the key still fails Origin.
        assertFalse("foreign origin", allows(KEY, "localhost:" + PORT, "http://evil.example"));
        assertFalse("opaque origin", allows(KEY, "localhost:" + PORT, "null"));
        // Host/origin must be checked even with the right key - that's the point.
        assertFalse("wrong port origin", allows(KEY, "localhost:" + PORT, "http://localhost:18424"));
    }

    @Test
    public void hostAndOriginAreCaseAndPortTolerant() {
        assertTrue(allows(KEY, "LOCALHOST:" + PORT, "http://LOCALHOST:" + PORT));
        assertTrue("host without port", allows(KEY, "localhost", null));
        assertTrue("127.0.0.1 origin", allows(KEY, "127.0.0.1:" + PORT, "http://127.0.0.1:" + PORT));
    }

    @Test
    public void keysAreRandomPerLaunch() {
        assertNotEquals("two launches must not share a key",
                new LocalAuth().token(), new LocalAuth().token());
        assertEquals("token is 16 random bytes as hex", 32, new LocalAuth().token().length());
    }

    @Test
    public void dashboardUrlCarriesTheKey() {
        assertEquals("http://localhost:" + PORT + "/?t=" + KEY, auth.dashboardUrl(PORT));
        assertTrue(auth.dashboardUrl(PORT).contains(auth.token()));
    }
}
