package dev.simregion.app.core.compat;

/**
 * Narrow shell-UID Shizuku UserService interface.
 * Only supports runtime probe and transient sim_country_iso_override_string apply/restore.
 */
interface ISimRegionService {
    String probeRuntime();
    String applyCountryIso(int subId, String iso, String expectedOperatorNumeric);
    String restoreCountryIso(int subId, String iso, String expectedOperatorNumeric);
}
