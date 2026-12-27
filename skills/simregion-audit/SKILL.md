---
name: simregion-audit
description: One-pass static APK security, manifest flags, exported API surface, and v1/v2/v3 signing audit for SimRegion builds using ApkToolSkills riskScore and OWASP Mobile Top 10 checks.
---

# SimRegion APK Security & Signing Audit

Run a single-parse, structured-JSON security gate on any built `SimRegion` APK before installing or releasing.

## Workflow

### Step 1: One-Pass Batch Audit

```bash
python tools/simregion-cli.py run skills/simregion-audit/scripts/audit.json --apk app/build/outputs/apk/debug/app-debug.apk
```

Or run the consolidated report directly:

```bash
python tools/simregion-cli.py audit-apk --apk app/build/outputs/apk/debug/app-debug.apk
```

### Step 2: Verify Mandatory SimRegion Security Invariants

Check `simRegionInvariants` in the JSON output:
- `zeroInternetPermission == true` (no `android.permission.INTERNET`)
- `allowBackupDisabled == true` (`android:allowBackup="false"`)
- `cleartextDisabled == true` (`android:usesCleartextTraffic="false"`)
- `hostServiceNonExported == true` (`InstrumentationHostService` is strictly `exported="false"`)
- `shizukuProviderProtected == true` (`ShizukuProvider` guarded by `INTERACT_ACROSS_USERS_FULL`)
- `instrumentationRegistered == true` (`CarrierConfigInstrumentation` declared for Android 17+ delegation)
- `v2OrV3Signed == true` (Janus-safe APK signature scheme)

For release APKs, verify `allReleaseInvariantsPassed == true` (`debuggable == false` and `riskScore <= 20`).
