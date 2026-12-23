package com.moidclient.server;

import io.javalin.http.Context;
import io.javalin.websocket.WsContext;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;

/**
 * Per-launch access key for the local dashboard.
 *
 * Why this exists: CORS only governs whether a cross-origin page may *read*
 * a response, not whether a request executes - and WebSockets ignore CORS
 * entirely. Without a secret, any website the player visits could drive the
 * local server (import/wipe config, trigger an update check, push log lines).
 * A random key printed with the dashboard URL closes that class:
 *
 *  - cross-origin pages can't read the key (same-origin policy), so they
 *    can't authenticate their requests;
 *  - DNS-rebinding pages are caught by the Host check (their browser sends
 *    Host: attacker.example, never localhost);
 *  - the Origin check rejects cross-site WebSocket/POST attempts even if a
 *    key ever leaked into a page context.
 *
 * All three checks are cheap and run on every /api/* request and every WS
 * connect. The decision logic lives in {@link #allows(String, String, String, int)}
 * so it stays unit-testable without spinning up Javalin.
 */
public final class LocalAuth {
    /** 16 random bytes as hex - plenty against a local attacker, short enough to paste. */
    private static final int TOKEN_BYTES = 16;

    private final String token;

    public LocalAuth() {
        byte[] raw = new byte[TOKEN_BYTES];
        new SecureRandom().nextBytes(raw);
        StringBuilder sb = new StringBuilder(raw.length * 2);
        for (byte b : raw) {
            sb.append(Character.forDigit((b >> 4) & 0xF, 16));
            sb.append(Character.forDigit(b & 0xF, 16));
        }
        this.token = sb.toString();
    }

    /** Fixed-key constructor for tests. */
    LocalAuth(String token) {
        this.token = token;
    }

    public String token() {
        return token;
    }

    /** The URL to log and open: carries the key so the browser picks it up automatically. */
    public String dashboardUrl(int port) {
        return "http://localhost:" + port + "/?t=" + token;
    }

    /** HTTP request check (query key + Host + Origin). */
    public boolean allows(Context ctx, int port) {
        return allows(ctx.queryParam("t"), ctx.host(), ctx.header("Origin"), port);
    }

    /** WebSocket check: key travels as a query param (browsers can't set WS headers). */
    public boolean allows(WsContext ctx, int port) {
        return allows(ctx.queryParam("t"), ctx.host(), ctx.header("Origin"), port);
    }

    /**
     * Pure decision, kept free of Javalin types so tests can drive it directly.
     *
     * @param supplied the ?t= value (null when absent)
     * @param host     Host header / WsContext.host() - compared case-insensitively,
     *                 with or without the port (Javalin/Jetty disagree on this)
     * @param origin   Origin header; null/empty means a non-browser client,
     *                 which still has to present the key
     * @param port     the port the dashboard actually bound to
     */
    boolean allows(String supplied, String host, String origin, int port) {
        if (!keyMatches(supplied)) return false;
        if (!hostAllowed(host, port)) return false;
        return originAllowed(origin, port);
    }

    /** Constant-time key compare so the key can't be probed byte-by-byte. */
    private boolean keyMatches(String supplied) {
        if (supplied == null || supplied.isEmpty()) return false;
        return MessageDigest.isEqual(
                supplied.getBytes(StandardCharsets.UTF_8),
                token.getBytes(StandardCharsets.UTF_8));
    }

    private static boolean hostAllowed(String host, int port) {
        if (host == null || host.isBlank()) return false;
        String h = host.trim().toLowerCase(java.util.Locale.ROOT);
        // Accept with or without port - but only ever localhost/127.0.0.1,
        // which is all the dashboard ever prints. Anything else is rebinding.
        return isLocalHost(h) || isLocalHost(stripPort(h, port));
    }

    private static boolean originAllowed(String origin, int port) {
        if (origin == null || origin.isBlank()) return true; // curl / non-browser: key is enough
        String o = origin.trim().toLowerCase(java.util.Locale.ROOT);
        return o.equals("http://localhost:" + port)
                || o.equals("http://127.0.0.1:" + port);
    }

    private static boolean isLocalHost(String h) {
        return h.equals("localhost") || h.equals("127.0.0.1");
    }

    /** Drops ":<port>" only when it is the port we bound to (weird hosts keep their suffix). */
    private static String stripPort(String h, int port) {
        String suffix = ":" + port;
        return h.endsWith(suffix) ? h.substring(0, h.length() - suffix.length()) : h;
    }
}
