# SimRegion — AI Agent Guide

`SimRegion` (`dev.simregion.app`) is a no-root Android SIM country code (`sim_country_iso_override_string`) override app built for Android 8–17+ (API 26–37) with a hardware-spec-inspired monochrome UI, paired with an AI-native JSON CLI and Agent Skills.

## Quick Commands

```bash
# Build and run JVM unit tests
./gradlew.bat :app:testDebugUnitTest :app:assembleDebug

# Discover all CLI capabilities in JSON
python tools/simregion-cli.py help --format=json

# Run one-pass APK security & signing audit (ApkToolSkills-aligned)
python tools/simregion-cli.py run skills/simregion-audit/scripts/audit.json --apk app/build/outputs/apk/debug/app-debug.apk

# Preflight connected Android device and read SIM state
python tools/simregion-cli.py run skills/simregion-ops/scripts/preflight.json
```

## Non-Negotiable Security Invariants

1. **Transient single-key write only**: `CarrierConfigInstrumentation` writes ONLY `sim_country_iso_override_string` with `persistent = false`. Never pass `null` to `overrideConfig()` and never write other CarrierConfig keys.
2. **Minimal permissions**: Only `android.permission.READ_PHONE_STATE`. Never add `INTERNET` or storage permissions.
3. **Manifest hardening**: `allowBackup="false"`, `usesCleartextTraffic="false"`, `InstrumentationHostService` strictly `exported="false"`, `ShizukuProvider` guarded by `INTERACT_ACROSS_USERS_FULL`.
4. **SIM identity guard**: Always validate 5–6 digit `operatorNumeric` before writing or restoring; never apply a snapshot across a changed SIM card.
5. **UI design discipline**: Pure white paper `#FFFFFF`, neutral greys `#F3F3F3/#D9D9D9/#686868/#242424`, black display glass `#0A0A0A`, single glow accent `#94FF88` (at most 2 occurrences per screen, inside glass only), zero emoji, monospace strictly for Latin/digits (never Chinese).

## Skills Included

| Skill | Path | Purpose |
|---|---|---|
| `simregion-audit` | `skills/simregion-audit/SKILL.md` | Static APK security audit, OWASP checks, v1/v2/v3 signing verify |
| `simregion-ops` | `skills/simregion-ops/SKILL.md` | ADB device preflight, dual-SIM ISO inspection, deploy & launch |
