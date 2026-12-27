<div align="center">

# SimRegion

**No-Root Android SIM Country ISO Override · Built for Android 17+ & Strict OEM ROMs**

[简体中文](README.md) · **English** · [AI Agent Guide (CLAUDE.md)](CLAUDE.md)

[![Download APK](https://img.shields.io/badge/GitHub%20Releases-Download%20APK%20v1.0.0-1f6f3b?style=flat-square)](https://github.com/Leon-Ning-san/SimRegion/releases/latest)
[![Android](https://img.shields.io/badge/Android-8.0%20--%2017%2B%20(API%2026--37)-242424?style=flat-square)](app/build.gradle.kts)
[![No Root](https://img.shields.io/badge/Root-Not%20Required%20(Shizuku)-242424?style=flat-square)](https://github.com/RikkaApps/Shizuku)
[![Zero Network](https://img.shields.io/badge/Network%20Permission-None%20(Offline)-141414?style=flat-square&labelColor=242424&color=1f6f3b)](app/src/main/AndroidManifest.xml)
[![AI Native](https://img.shields.io/badge/AI--Native-JSON%20CLI%20%2B%20Skills-242424?style=flat-square)](tools/simregion-cli.py)
[![License](https://img.shields.io/badge/License-Apache--2.0-686868?style=flat-square)](LICENSE)

*No Root · No Bootloader Unlock · No Physical SIM Modification · Fully Offline · Safe Single-Key Restore*

<br />

<img src="docs/ui-preview.png" alt="SimRegion four-screen UI preview (sanitized demo data): Dual-SIM pixel display, technical SIM diagram, 5-stage diagnostics, and hardware rating plate" width="100%" />

<sub>Four-screen UI preview (sanitized demo data): Slot 1 overridden to <code>JP</code> while Slot 2 stays on <code>CN</code>, with all 5 runtime diagnostic checks passing.</sub>

</div>

---

## Why SimRegion?

Many apps, AI platforms, and region-gated services inspect Android's system-reported **SIM country code (`simCountryIso`)** to determine regional availability. Traditional no-root utilities often break on **Android 17** and hardened OEM builds because Telephony rejects `CarrierConfigManager.overrideConfig()` invoked directly by the shell UID (`2000`).

**SimRegion** solves this cleanly with a narrow, auditable, hardware-spec-inspired Android app paired with an AI-native JSON CLI and static APK security gate:

| Capability | Root / System Mods | Legacy No-Root Tools | **SimRegion** |
|---|---|---|---|
| Root / Unlocked Bootloader | Required | Not required (Shizuku) | **Not required (Shizuku)** |
| Android 17+ / Hardened OEMs | Varies | Direct shell calls rejected | **3-process short-lived Instrumentation delegation** |
| Dual-SIM Support | Complex | Basic | **Independent per-slot control + 10:9 pixel display** |
| Safe Restoration | Risky | Hardcoded single MCC or `null` wipe | **55+ global single-ISO MCC table, never passes `null`** |
| Live Diagnostics | Manual logcat hunting | None | **5-stage live `D_01–D_05` probe + JSON export** |
| Privacy & Auditability | Unverified | No audit tooling | **Zero `INTERNET` permission + built-in static APK audit CLI** |

---

## Key Features

### 1. Android 17+ Compatible Delegated Override Engine
- **3-process isolation**: `:ui` keeps `MainActivity` and `ShizukuProvider` alive across `am instrument --no-restart`; a non-exported `InstrumentationHostService` anchors the default process; a narrow Shizuku `UserService` coordinates the short-lived `CarrierConfigInstrumentation`.
- **One-time Token + UID Handshake**: Verifies a per-run UUID token and package UID ownership before calling `IActivityManager.startDelegateShellPermissionIdentity()` for `MODIFY_PHONE_STATE` and `READ_PHONE_STATE` only.
- **Pre-flight Legacy Guard**: On Android 14 and below (`API < 35`), aborts before starting if another shell permission delegation is already active so third-party tools are never disturbed.

### 2. Strict Safety Boundaries
- **Single transient key only**: Writes strictly `sim_country_iso_override_string` with `persistent = false`. Never modifies physical SIM data, MCC/MNC, IMSI, or carrier names.
- **Non-destructive restore**: Writes back only the resolved original ISO code—never passes `null` to `overrideConfig()`, leaving VoLTE/5G or other tools' CarrierConfig overrides untouched.
- **Global MCC Table + SIM Identity Lock**: Resolves 55+ unambiguous ITU-T E.212 single-ISO MCCs automatically while requiring local `subId + operatorNumeric` snapshots for multi-territory MCCs (`310`, `234`, etc.). Refuses to apply or restore across mismatched SIM identities.
- **Offline by design**: Declares only `android.permission.READ_PHONE_STATE` (zero network/storage permissions), with `allowBackup="false"` and `usesCleartextTraffic="false"`.

### 3. Hardware Spec-Sheet UI (4-Tab Architecture)
- **Slots (`卡槽`)**: 10:9 dot-matrix 5×7 pixel display with status LED, dual-SIM live status rows, and guided Shizuku setup.
- **Region (`地区`)**: Studio-sweep technical Nano-SIM figure (`FIG. 01` with dimension lines), spec grid, 36 searchable region presets, custom 2-letter ASCII ISO input, and floating pill controls.
- **Diagnostics (`诊断`)**: Live `D_01–D_05` telemetry screen, real-time `probe` verification of `CarrierConfigManager.overrideConfig(...)`, and one-tap structured JSON copy.
- **Device (`本机`)**: 2×2 hardware rating plate with generated barcode, bounded 3-column pixel readout strip, `FIG. 02` slot swatch tray, and transparent security invariants.

### 4. AI-Native JSON CLI & Agent Skills
Inspired by [ApkToolSkills](https://github.com/android-security-engineer/ApkToolSkills):
- [`tools/simregion-cli.py`](tools/simregion-cli.py): Structured JSON stdout for every command (`help --format=json`, `audit-apk`, `manifest-flags`, `api-surface`, `signing`, `device-status`, `sim-state`, `deploy`, `launch`, plus shared-context `run`/`pipe` batching with error isolation).
- Ready-to-use Agent Skills: [`skills/simregion-audit`](skills/simregion-audit/SKILL.md) (OWASP Mobile Top 10 & v2/v3 signing gate) and [`skills/simregion-ops`](skills/simregion-ops/SKILL.md) (ADB preflight, deploy, and SIM telemetry).

---

## Quick Start

1. Install and start [Shizuku](https://github.com/RikkaApps/Shizuku) (Wireless Debugging, ADB, or Root).
2. Download the signed release APK (`SimRegion-v1.0.0-release.apk`) from **[GitHub Releases](https://github.com/Leon-Ning-san/SimRegion/releases/latest)**, install it, and grant **Phone State** and **Shizuku** permissions.
3. Open **Diagnostics (`诊断`)** to verify `D_01–D_05` pass, then pick a slot & region in **Region (`地区`)** and apply. Use **Restore (`还原默认`)** anytime to revert cleanly.

> **Note**: Overrides are intentionally non-persistent and may reset after a reboot, SIM refresh, or OS update. `networkCountryIso` continues to reflect your physical radio network—this is expected.

### Beginner-Friendly Shizuku Setup Guide (No PC · Android 11+)

> **Prerequisites**: ① **Android 11 or higher**; ② Connected to **Wi-Fi** (Wireless Debugging requires Wi-Fi, not cellular data).

1. **Enable Notifications for Shizuku (Critical)**
   - Go to **Settings → Apps → Shizuku → Notifications** and turn on **Allow notifications** (required so the pairing code input box appears in the notification shade).
2. **Enable Developer Options**
   - Go to **Settings → About phone** and **tap Build number / OS version 7 times** until you see *"You are now a developer"*.
3. **Pair & Start Shizuku via Wireless Debugging (One-Time Pairing)**
   - Open **Shizuku** → **Start via Wireless debugging** → tap **Pairing** → open **Developer options**.
   - Toggle **Wireless debugging** ON, then **tap its label** to open the details page.
   - Tap **Pair device with pairing code** — keep the **6-digit code popup open**!
   - **Pull down the notification shade**, tap **Enter pairing code** on the Shizuku notification, type the 6 digits, and submit.
   - Return to **Shizuku** and tap **Start**; wait 2–3 seconds until it says **Shizuku is running**.
4. **Authorize SimRegion & Switch Region**
   - Open **SimRegion**, grant **Phone State** and **Shizuku** permissions, verify `5/5 PASS` in **Diagnostics**, then apply or restore your SIM country code in **Region**.

<details>
<summary><b>Troubleshooting Quick Reference (Click to expand)</b></summary>

| Issue | Quick Fix |
|---|---|
| Wireless debugging won't turn on | Connect to a **Wi-Fi** network first (mobile data is not supported) |
| No pairing input box in notification shade | Re-check Step 1 (**Allow notifications** for Shizuku) or open Shizuku in split-screen / floating window |
| Stuck on "Starting" | Toggle **Wireless debugging** OFF and back ON in Developer options, then tap **Start** again |
| Permission errors on ColorOS / OxygenOS / Realme UI | Enable **Disable permission monitoring** near the bottom of Developer options |
| Stops working after reboot | Normal — no re-pairing needed; just re-enable Wireless debugging, tap **Start** in Shizuku (3s), and re-apply in SimRegion |
| Android 10 or no Wi-Fi | Enable **USB debugging**, connect to a PC, and run Shizuku's official `adb` start command shown in the app |

</details>

---

## Build, Test & Static Security Audit

Requires Android SDK (API 36) and JDK 17+ (built with Gradle 9.4.1 + AGP 9.1.1).

```bash
# Run JVM unit tests and build Debug APK
./gradlew :app:testDebugUnitTest :app:assembleDebug

# Build Release APK and run Vital Lint
./gradlew :app:assembleRelease

# Run one-pass static APK security, manifest, and signing audit (JSON output)
python tools/simregion-cli.py run skills/simregion-audit/scripts/audit.json --apk app/build/outputs/apk/debug/app-debug.apk

# Run CLI automated test suite
python -m unittest tools/test_cli.py -v

# Preflight connected device, install, and launch via CLI
python tools/simregion-cli.py run skills/simregion-ops/scripts/preflight.json
python tools/simregion-cli.py deploy --apk app/build/outputs/apk/debug/app-debug.apk
python tools/simregion-cli.py launch
```

### Verification Summary
- **Hardware verified**: Tested live on a Dual-SIM Android handset — dual-SIM detection, live `D_01–D_05` runtime probe, and Slot 1 `CN → JP` transient override confirmed via both Telephony API and `adb getprop gsm.sim.operator.iso-country`.
- **Automated gates**: 9/9 Android unit tests passed, 4/4 CLI integration tests passed, GitHub Actions CI passed, Release Vital Lint passed with 0 errors, signed release APK verified with v2+v3 schemes (`riskScore: 2/100`, zero `INTERNET` permission, `allowBackup=false`, `unprotectedNonLauncherCount=0`).

---

## Credits & License

- Licensed under [Apache License 2.0](LICENSE).
- No-root SIM country override and Android 17 delegated instrumentation architecture inspired by:
  - [Ackites/Nrfr](https://github.com/Ackites/Nrfr) (Apache-2.0)
  - [JHR-deve/Nrfr-Android17](https://github.com/JHR-deve/Nrfr-Android17) (Apache-2.0 / MIT)
  - [Ritel-T/SamsungRegionOverride](https://github.com/Ritel-T/SamsungRegionOverride) (MIT)
- AI-native JSON CLI, Agent Skills, and OWASP APK security audit workflow inspired by:
  - [android-security-engineer/ApkToolSkills](https://github.com/android-security-engineer/ApkToolSkills) (Apache-2.0)
- UI visual design is an original monochrome hardware-spec aesthetic with zero third-party trademarks, logos, or proprietary assets.
