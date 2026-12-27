---
name: simregion-ops
description: Preflight connected Android devices over ADB, inspect dual-SIM country ISO & physical MCC state, deploy SimRegion APK, and launch the app with structured JSON outputs.
---

# SimRegion Device Operations & Preflight

## Workflow

### Step 1: Inspect Connected Device and SIM Telemetry in One Pass

```bash
python tools/simregion-cli.py run skills/simregion-ops/scripts/preflight.json
```

### Step 2: Deploy and Launch

```bash
python tools/simregion-cli.py deploy --apk app/build/outputs/apk/debug/app-debug.apk
python tools/simregion-cli.py launch
```

### Step 3: Verify Post-Change SIM Country ISO

```bash
python tools/simregion-cli.py sim-state
```

Compare `simCountryIso` (reported by Telephony to apps) with `networkCountryIso` and `inferredPhysicalIso` (derived from `operatorNumeric` MCC).
