package dev.simregion.app.core.compat;

import android.content.Context;

/**
 * Narrow Shizuku UserService running under shell UID.
 * Exposes ONLY runtime probe and transient sim_country_iso_override_string apply/restore.
 */
public final class SimRegionUserService extends ISimRegionService.Stub {
    public SimRegionUserService() {}

    public SimRegionUserService(Context context) {}

    @Override
    public String probeRuntime() {
        return runSafely(CarrierConfigBridge::probeRuntime);
    }

    @Override
    public String applyCountryIso(int subId, String iso, String expectedOperatorNumeric) {
        return runSafely(() -> CarrierConfigBridge.applyTransient(
                subId, iso, expectedOperatorNumeric
        ));
    }

    @Override
    public String restoreCountryIso(int subId, String iso, String expectedOperatorNumeric) {
        return runSafely(() -> CarrierConfigBridge.restoreTransient(
                subId, iso, expectedOperatorNumeric
        ));
    }

    public void destroy() {
        System.exit(0);
    }

    private interface Operation {
        String run() throws Exception;
    }

    private static String runSafely(Operation op) {
        try {
            return op.run();
        } catch (Throwable error) {
            return "ERROR: " + error.getClass().getSimpleName() + ": " + error.getMessage();
        }
    }
}
