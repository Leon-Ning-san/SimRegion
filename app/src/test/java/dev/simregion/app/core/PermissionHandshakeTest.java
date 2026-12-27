package dev.simregion.app.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.util.Collections;
import java.util.concurrent.atomic.AtomicInteger;

import dev.simregion.app.core.compat.PermissionHandshake;

public class PermissionHandshakeTest {
    @Test
    public void delegatesOnceForExactTokenAndValidAppUid() {
        AtomicInteger delegatedUid = new AtomicInteger(-1);
        PermissionHandshake handshake = new PermissionHandshake("token-abc-1234", delegatedUid::set);

        handshake.acceptLine(PermissionHandshake.STATUS_PREFIX + "wrong-token:10234");
        assertEquals(-1, delegatedUid.get());

        handshake.acceptLine(PermissionHandshake.STATUS_PREFIX + "token-abc-1234:10234");
        handshake.acceptLine(PermissionHandshake.STATUS_PREFIX + "token-abc-1234:10235");
        handshake.throwIfFailed();
        assertEquals(10234, delegatedUid.get());
    }

    @Test
    public void rejectsShellAndSystemUids() {
        for (int badUid : new int[]{0, 1000, 2000, 9999, -1}) {
            PermissionHandshake handshake = new PermissionHandshake(
                    "token-xyz-9999",
                    uid -> fail("Must never delegate to non-app UID " + uid)
            );
            handshake.acceptLine(PermissionHandshake.STATUS_PREFIX + "token-xyz-9999:" + badUid);
            try {
                handshake.throwIfFailed();
                fail("Expected SecurityException wrapper for UID " + badUid);
            } catch (IllegalStateException expected) {
                // expected
            }
        }
    }

    @Test
    public void preflightProtectsOlderAndroidWhenAnotherDelegationIsActive() {
        PermissionHandshake.ensureLegacyDelegationAvailable(34, Collections::emptyList);
        try {
            PermissionHandshake.ensureLegacyDelegationAvailable(
                    34,
                    () -> Collections.singletonList("android.permission.READ_PHONE_STATE")
            );
            fail("Expected failure when existing delegation is present on API 34");
        } catch (IllegalStateException expected) {
            // expected
        }
        // API 35+ skips legacy global guard because AMS revokes per-instrumentation delegation.
        PermissionHandshake.ensureLegacyDelegationAvailable(35, () -> {
            throw new AssertionError("Should not invoke legacy reader on API 35+");
        });
    }
}
