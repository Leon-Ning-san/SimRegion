package dev.simregion.app.core.compat;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;

/**
 * One-time token and UID handshake between CarrierConfigInstrumentation (app UID)
 * and CarrierConfigBridge (Shizuku shell UID).
 *
 * Adapted conceptually from Android's delegated shell permission identity pattern
 * (see Ritel-T/SamsungRegionOverride MIT and JHR-deve/Nrfr-Android17).
 */
public final class PermissionHandshake {
    public static final String ARG_TOKEN = "sr_perm_token";
    public static final String STATUS_KEY = "sr_perm_req";
    public static final String STATUS_PREFIX = "INSTRUMENTATION_STATUS: " + STATUS_KEY + "=";
    public static final long TIMEOUT_MILLIS = 5000L;

    public interface Grant {
        void grant(int uid) throws Exception;
    }

    public interface Sleeper {
        void sleep(long millis) throws InterruptedException;
    }

    public interface DelegationReader {
        List<String> read() throws Exception;
    }

    private final String token;
    private final Grant grant;
    private boolean attempted;
    private volatile Throwable failure;

    public PermissionHandshake(String token, Grant grant) {
        this.token = token;
        this.grant = grant;
    }

    public synchronized void acceptLine(String line) {
        if (line == null) return;
        String prefix = STATUS_PREFIX + token + ":";
        if (!line.startsWith(prefix) || attempted) {
            return;
        }
        attempted = true;
        try {
            int uid = Integer.parseInt(line.substring(prefix.length()).trim());
            int appId = uid % 100000;
            if (uid < 0 || appId < 10000 || appId > 19999) {
                throw new SecurityException("Rejected non-application UID: " + uid);
            }
            grant.grant(uid);
        } catch (Exception error) {
            failure = error;
        }
    }

    public void throwIfFailed() {
        Throwable error = failure;
        if (error != null) {
            throw new IllegalStateException(
                    "delegate permissions: " + error.getClass().getName() + ": " + error.getMessage(),
                    error
            );
        }
    }

    /**
     * Android 15+ (API 35+) isolates and revokes only the finishing instrumentation's delegation.
     * On older releases, abort pre-flight if another shell permission delegation is already active
     * so we never disturb another tool.
     */
    public static void ensureLegacyDelegationAvailable(int sdkInt, DelegationReader reader) {
        if (sdkInt >= 35) {
            return;
        }
        final List<String> existing;
        try {
            existing = reader.read();
        } catch (Exception error) {
            throw new IllegalStateException(
                    "Cannot read existing shell permission delegation before start",
                    error
            );
        }
        if (existing == null || !existing.isEmpty()) {
            throw new IllegalStateException(
                    "Another shell permission delegation is active on API " + sdkInt
                            + "; aborting without modifying CarrierConfig"
            );
        }
    }

    public static void awaitPermissions(
            BooleanSupplier granted,
            LongSupplier clock,
            Sleeper sleeper
    ) throws InterruptedException {
        long started = clock.getAsLong();
        while (!granted.getAsBoolean()) {
            long remaining = TIMEOUT_MILLIS - (clock.getAsLong() - started);
            if (remaining <= 0) {
                throw new IllegalStateException(
                        "Shell permission delegation timed out after " + TIMEOUT_MILLIS + " ms"
                );
            }
            sleeper.sleep(Math.min(50L, remaining));
        }
    }
}
