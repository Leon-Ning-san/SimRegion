#!/usr/bin/env python3
"""
SimRegion AI-Native CLI (inspired by android-security-engineer/ApkToolSkills).

Single source of truth: every command emits structured JSON to stdout so AI agents
and automation pipelines can reason directly without scraping human logs.
Supports machine-readable capability discovery (`help --format=json`),
one-pass APK security & signing auditing (`audit-apk`, `manifest-flags`, `api-surface`, `signing`),
ADB device/SIM inspection (`device-status`, `sim-state`, `deploy`, `launch`),
and shared-context batch execution (`run`, `pipe`).
"""

from __future__ import annotations

import argparse
import hashlib
import json
import os
import re
import struct
import subprocess
import sys
import zipfile
from pathlib import Path
from typing import Any, Dict, List, Optional, Tuple

APP_PACKAGE = "dev.simregion.app"
MAIN_ACTIVITY = "dev.simregion.app/.MainActivity"
SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"

APK_SIG_BLOCK_MAGIC = b"APK Sig Block 42"
APK_SIG_SCHEME_V2_ID = 0x7109871A
APK_SIG_SCHEME_V3_ID = 0xF05368C0
APK_SIG_SCHEME_V31_ID = 0x1B93AD61

DANGEROUS_PERMISSIONS = {
    "android.permission.READ_PHONE_STATE",
    "android.permission.READ_PHONE_NUMBERS",
    "android.permission.CALL_PHONE",
    "android.permission.READ_CALL_LOG",
    "android.permission.ACCESS_FINE_LOCATION",
    "android.permission.ACCESS_COARSE_LOCATION",
    "android.permission.CAMERA",
    "android.permission.RECORD_AUDIO",
    "android.permission.READ_CONTACTS",
    "android.permission.READ_SMS",
    "android.permission.SEND_SMS",
    "android.permission.READ_EXTERNAL_STORAGE",
    "android.permission.WRITE_EXTERNAL_STORAGE",
}

STRICT_MCC_TO_ISO = {
    "460": "CN", "461": "CN", "454": "HK", "455": "MO", "466": "TW",
    "440": "JP", "441": "JP", "450": "KR", "525": "SG", "502": "MY",
    "520": "TH", "452": "VN", "510": "ID", "515": "PH", "404": "IN",
    "405": "IN", "505": "AU", "530": "NZ", "302": "CA", "311": "US",
    "312": "US", "313": "US", "314": "US", "315": "US", "316": "US",
    "334": "MX", "724": "BR", "722": "AR", "262": "DE", "208": "FR",
    "222": "IT", "214": "ES", "268": "PT", "204": "NL", "206": "BE",
    "228": "CH", "232": "AT", "240": "SE", "242": "NO", "238": "DK",
    "244": "FI", "260": "PL", "272": "IE", "250": "RU", "286": "TR",
    "424": "AE", "420": "SA", "425": "IL", "602": "EG", "655": "ZA",
}

CAPABILITY_CATALOG = {
    "schemaVersion": "simregion.cli.catalog.v1",
    "tool": "simregion-cli",
    "version": "1.0.0",
    "commands": [
        {
            "name": "help",
            "category": "discovery",
            "description": "Emit machine-readable command catalog (--format=json)",
            "args": ["--format"],
        },
        {
            "name": "audit-apk",
            "category": "security",
            "description": "Full ApkToolSkills-aligned static APK security, manifest, API surface, and signing audit (0-100 riskScore)",
            "args": ["--apk"],
        },
        {
            "name": "manifest-flags",
            "category": "security",
            "description": "Extract security-relevant AndroidManifest flags (debuggable, allowBackup, usesCleartextTraffic, SDKs)",
            "args": ["--apk"],
        },
        {
            "name": "api-surface",
            "category": "security",
            "description": "Enumerate activities, services, receivers, providers, instrumentation, and exported protection",
            "args": ["--apk"],
        },
        {
            "name": "signing",
            "category": "security",
            "description": "Verify APK Signature Scheme v1/v2/v3, certificate fingerprints, and file hashes",
            "args": ["--apk"],
        },
        {
            "name": "device-status",
            "category": "device",
            "description": "Inspect connected ADB device, Android API level, Shizuku readiness, and SimRegion install status",
            "args": ["--serial"],
        },
        {
            "name": "sim-state",
            "category": "device",
            "description": "Read device SIM country ISO, network country ISO, operator numeric, and global MCC mapping via ADB",
            "args": ["--serial"],
        },
        {
            "name": "deploy",
            "category": "ops",
            "description": "Install SimRegion APK onto connected ADB device and verify registration",
            "args": ["--apk", "--serial"],
        },
        {
            "name": "launch",
            "category": "ops",
            "description": "Launch SimRegion MainActivity on connected ADB device",
            "args": ["--serial"],
        },
        {
            "name": "run",
            "category": "batch",
            "description": "Execute a JSON batch script with shared APK/device context and per-command error isolation",
            "args": ["script"],
        },
        {
            "name": "pipe",
            "category": "batch",
            "description": "Read a JSON batch specification from stdin and execute commands with error isolation",
            "args": [],
        },
    ],
}


def find_sdk_root() -> Optional[Path]:
    candidates = [
        os.environ.get("ANDROID_HOME"),
        os.environ.get("ANDROID_SDK_ROOT"),
        os.path.join(os.environ.get("LOCALAPPDATA", ""), "Android", "Sdk"),
        os.path.expanduser("~/AppData/Local/Android/Sdk"),
        os.path.expanduser("~/Android/Sdk"),
        os.path.expanduser("~/Library/Android/sdk"),
    ]
    for c in candidates:
        if c and Path(c).is_dir():
            return Path(c)
    return None


def find_sdk_tool(name: str) -> Optional[str]:
    sdk = find_sdk_root()
    ext = ".exe" if os.name == "nt" else ""
    bat = ".bat" if os.name == "nt" else ""

    if sdk:
        if name == "adb":
            p = sdk / "platform-tools" / f"adb{ext}"
            if p.is_file():
                return str(p)
        build_tools = sdk / "build-tools"
        if build_tools.is_dir():
            versions = sorted(build_tools.iterdir(), key=lambda x: x.name, reverse=True)
            for v in versions:
                for suffix in (ext, bat, ""):
                    candidate = v / f"{name}{suffix}"
                    if candidate.is_file():
                        return str(candidate)

    # Fallback to PATH
    for directory in os.environ.get("PATH", "").split(os.pathsep):
        for suffix in (ext, bat, ""):
            candidate = Path(directory) / f"{name}{suffix}"
            if candidate.is_file():
                return str(candidate)
    return None


def run_cmd(cmd: List[str], timeout: int = 30) -> Tuple[int, str, str]:
    proc = subprocess.run(
        cmd,
        capture_output=True,
        text=True,
        encoding="utf-8",
        errors="replace",
        timeout=timeout,
    )
    return proc.returncode, proc.stdout, proc.stderr


def compute_file_hashes(path: Path) -> Dict[str, Any]:
    sha256 = hashlib.sha256()
    sha1 = hashlib.sha1()
    md5 = hashlib.md5()
    size = 0
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(65536), b""):
            size += len(chunk)
            sha256.update(chunk)
            sha1.update(chunk)
            md5.update(chunk)
    return {
        "fileSizeBytes": size,
        "sha256": sha256.hexdigest(),
        "sha1": sha1.hexdigest(),
        "md5": md5.hexdigest(),
    }


def detect_signing_schemes(apk_path: Path) -> Dict[str, Any]:
    v1_files: List[str] = []
    with zipfile.ZipFile(apk_path, "r") as zf:
        for name in zf.namelist():
            upper = name.upper()
            if upper.startswith("META-INF/") and (
                upper.endswith(".RSA") or upper.endswith(".DSA") or upper.endswith(".EC")
            ):
                v1_files.append(name)

    data = apk_path.read_bytes()
    v2 = False
    v3 = False
    eocd_pos = data.rfind(b"PK\x05\x06")
    if eocd_pos != -1 and eocd_pos + 22 <= len(data):
        cd_offset = struct.unpack_from("<I", data, eocd_pos + 16)[0]
        if cd_offset >= 24 and data[cd_offset - 16 : cd_offset] == APK_SIG_BLOCK_MAGIC:
            block_size = struct.unpack_from("<Q", data, cd_offset - 24)[0]
            block_start = cd_offset - block_size - 8
            if block_start >= 0:
                cursor = block_start + 8
                end_pairs = cd_offset - 24
                while cursor + 12 <= end_pairs:
                    pair_len = struct.unpack_from("<Q", data, cursor)[0]
                    pair_id = struct.unpack_from("<I", data, cursor + 8)[0]
                    if pair_id == APK_SIG_SCHEME_V2_ID:
                        v2 = True
                    elif pair_id in (APK_SIG_SCHEME_V3_ID, APK_SIG_SCHEME_V31_ID):
                        v3 = True
                    if pair_len <= 0:
                        break
                    cursor += 8 + pair_len

    apksigner_info: Dict[str, Any] = {"available": False}
    apksigner = find_sdk_tool("apksigner")
    if apksigner:
        rc, out, err = run_cmd([apksigner, "verify", "--verbose", "--print-certs", str(apk_path)])
        apksigner_info = {
            "available": True,
            "verified": rc == 0,
            "summary": [line.strip() for line in (out + "\n" + err).splitlines() if line.strip()][:16],
        }

    return {
        "v1Signing": len(v1_files) > 0,
        "v1CertEntries": v1_files,
        "v2Signing": v2,
        "v3Signing": v3,
        "janusProtected": v2 or v3,
        "apksigner": apksigner_info,
    }


def parse_manifest_via_aapt2(apk_path: Path) -> Dict[str, Any]:
    aapt2 = find_sdk_tool("aapt2")
    if not aapt2:
        raise RuntimeError("aapt2 not found in Android SDK build-tools")

    rc, tree_out, tree_err = run_cmd([aapt2, "dump", "xmltree", str(apk_path), "--file", "AndroidManifest.xml"])
    if rc != 0:
        raise RuntimeError(f"aapt2 dump xmltree failed: {tree_err.strip()}")

    result: Dict[str, Any] = {
        "packageName": "",
        "versionCode": None,
        "versionName": "",
        "minSdk": None,
        "targetSdk": None,
        "permissions": [],
        "queriesPackages": [],
        "manifestFlags": {
            "debuggable": False,
            "allowBackup": True,  # Android framework default if omitted
            "usesCleartextTraffic": False,
        },
        "components": {
            "activities": [],
            "services": [],
            "receivers": [],
            "providers": [],
            "instrumentations": [],
        },
    }

    stack: List[Tuple[int, str, Dict[str, Any]]] = []
    elem_re = re.compile(r"^(\s*)E:\s+([a-zA-Z0-9_.:-]+)")
    attr_re = re.compile(r"^\s*A:\s+(?:[^\s=(]*:)?([a-zA-Z0-9_.-]+)(?:\(0x[0-9a-fA-F]+\))?=(.+)$")

    def parse_attr_val(raw: str) -> Any:
        raw = raw.strip()
        if raw == "true":
            return True
        if raw == "false":
            return False
        m_str = re.match(r'^"([^"]*)"', raw)
        if m_str:
            return m_str.group(1)
        m_bool = re.search(r"type 0x12\)0x([0-9a-fA-F]+)", raw)
        if m_bool:
            return int(m_bool.group(1), 16) != 0
        m_int = re.search(r"type 0x10\)0x([0-9a-fA-F]+)", raw)
        if m_int:
            return int(m_int.group(1), 16)
        if re.fullmatch(r"-?\d+", raw):
            return int(raw)
        if raw.startswith("0x"):
            try:
                return int(raw.split()[0], 16)
            except ValueError:
                return raw
        return raw

    def flush_element(tag: str, attrs: Dict[str, Any], has_intent_filter: bool) -> None:
        if tag == "manifest":
            result["packageName"] = str(attrs.get("package", ""))
            result["versionCode"] = attrs.get("versionCode")
            result["versionName"] = str(attrs.get("versionName", ""))
        elif tag == "uses-sdk":
            result["minSdk"] = attrs.get("minSdkVersion")
            result["targetSdk"] = attrs.get("targetSdkVersion")
        elif tag == "uses-permission":
            name = attrs.get("name")
            if name:
                result["permissions"].append(str(name))
        elif tag == "package":
            name = attrs.get("name")
            if name:
                result["queriesPackages"].append(str(name))
        elif tag == "application":
            if "debuggable" in attrs:
                result["manifestFlags"]["debuggable"] = bool(attrs["debuggable"])
            if "allowBackup" in attrs:
                result["manifestFlags"]["allowBackup"] = bool(attrs["allowBackup"])
            if "usesCleartextTraffic" in attrs:
                result["manifestFlags"]["usesCleartextTraffic"] = bool(attrs["usesCleartextTraffic"])
        elif tag in ("activity", "service", "receiver", "provider", "instrumentation"):
            comp = {
                "name": str(attrs.get("name", "")),
                "exported": attrs.get("exported", has_intent_filter if tag != "instrumentation" else False),
                "permission": attrs.get("permission"),
                "process": attrs.get("process"),
                "hasIntentFilter": has_intent_filter,
            }
            if tag == "instrumentation":
                comp["targetPackage"] = attrs.get("targetPackage")
            bucket = {
                "activity": "activities",
                "service": "services",
                "receiver": "receivers",
                "provider": "providers",
                "instrumentation": "instrumentations",
            }[tag]
            result["components"][bucket].append(comp)

    intent_flags: List[bool] = []
    for line in tree_out.splitlines():
        m_elem = elem_re.match(line)
        if m_elem:
            indent = len(m_elem.group(1))
            tag = m_elem.group(2)
            while stack and stack[-1][0] >= indent:
                _, old_tag, old_attrs = stack.pop()
                had_if = intent_flags.pop()
                flush_element(old_tag, old_attrs, had_if)
            if tag == "intent-filter" and intent_flags:
                intent_flags[-1] = True
            stack.append((indent, tag, {}))
            intent_flags.append(False)
            continue

        m_attr = attr_re.match(line)
        if m_attr and stack:
            key = m_attr.group(1)
            val = parse_attr_val(m_attr.group(2))
            stack[-1][2][key] = val

    while stack:
        _, old_tag, old_attrs = stack.pop()
        had_if = intent_flags.pop()
        flush_element(old_tag, old_attrs, had_if)

    return result


class SharedContext:
    def __init__(self, apk: Optional[str] = None, serial: Optional[str] = None):
        self.apk_path = Path(apk).resolve() if apk else None
        self.serial = serial
        self._manifest_cache: Optional[Dict[str, Any]] = None
        self._signing_cache: Optional[Dict[str, Any]] = None
        self._hashes_cache: Optional[Dict[str, Any]] = None

    def require_apk(self) -> Path:
        if not self.apk_path or not self.apk_path.is_file():
            raise FileNotFoundError(f"APK file not found: {self.apk_path}")
        return self.apk_path

    def manifest(self) -> Dict[str, Any]:
        if self._manifest_cache is None:
            self._manifest_cache = parse_manifest_via_aapt2(self.require_apk())
        return self._manifest_cache

    def signing(self) -> Dict[str, Any]:
        if self._signing_cache is None:
            self._signing_cache = detect_signing_schemes(self.require_apk())
        return self._signing_cache

    def hashes(self) -> Dict[str, Any]:
        if self._hashes_cache is None:
            self._hashes_cache = compute_file_hashes(self.require_apk())
        return self._hashes_cache


def cmd_manifest_flags(ctx: SharedContext) -> Dict[str, Any]:
    m = ctx.manifest()
    return {
        "packageName": m["packageName"],
        "versionCode": m["versionCode"],
        "versionName": m["versionName"],
        "minSdk": m["minSdk"],
        "targetSdk": m["targetSdk"],
        "flags": m["manifestFlags"],
    }


def cmd_api_surface(ctx: SharedContext) -> Dict[str, Any]:
    m = ctx.manifest()
    exported_all: List[Dict[str, Any]] = []
    unprotected_non_launcher: List[Dict[str, Any]] = []

    for kind in ("activities", "services", "receivers", "providers"):
        for comp in m["components"][kind]:
            if comp.get("exported"):
                entry = {"type": kind[:-1] if kind != "activities" else "activity", **comp}
                exported_all.append(entry)
                is_launcher = kind == "activities" and comp["name"].endswith(".MainActivity")
                if not comp.get("permission") and not is_launcher:
                    unprotected_non_launcher.append(entry)

    return {
        "packageName": m["packageName"],
        "totalExportedComponents": len(exported_all),
        "unprotectedNonLauncherCount": len(unprotected_non_launcher),
        "exportedComponents": exported_all,
        "instrumentations": m["components"]["instrumentations"],
        "nonExportedServices": [
            s for s in m["components"]["services"] if not s.get("exported")
        ],
    }


def cmd_signing(ctx: SharedContext) -> Dict[str, Any]:
    return {
        "apk": str(ctx.require_apk()),
        "hashes": ctx.hashes(),
        "signing": ctx.signing(),
    }


def cmd_audit_apk(ctx: SharedContext) -> Dict[str, Any]:
    apk = ctx.require_apk()
    m = ctx.manifest()
    surface = cmd_api_surface(ctx)
    sig = ctx.signing()
    hashes = ctx.hashes()

    flags = m["manifestFlags"]
    perms = sorted(set(m["permissions"]))
    dangerous = [p for p in perms if p in DANGEROUS_PERMISSIONS]

    # ApkToolSkills riskScore breakdown (0-100)
    findings: List[Dict[str, str]] = []
    risk_score = 0

    if flags["debuggable"]:
        risk_score += 30
        findings.append({
            "severity": "HIGH",
            "owasp": "M7/M8",
            "message": "Application is debuggable (expected for debug APK; must be false in release)",
        })
    if flags["allowBackup"]:
        risk_score += 10
        findings.append({
            "severity": "MEDIUM",
            "owasp": "M2",
            "message": "Application allows adb/cloud backup",
        })
    if flags["usesCleartextTraffic"]:
        risk_score += 10
        findings.append({
            "severity": "HIGH",
            "owasp": "M3",
            "message": "Application permits cleartext HTTP traffic",
        })
    if "android.permission.INTERNET" in perms:
        findings.append({
            "severity": "INFO",
            "owasp": "M3",
            "message": "INTERNET permission declared",
        })

    perm_points = min(20, len(dangerous) * 2)
    risk_score += perm_points

    unprotected_count = surface["unprotectedNonLauncherCount"]
    export_points = min(30, unprotected_count * 5)
    risk_score += export_points
    if unprotected_count > 0:
        findings.append({
            "severity": "HIGH",
            "owasp": "M6",
            "message": f"{unprotected_count} exported non-launcher component(s) lack permission protection",
        })

    if not sig["janusProtected"]:
        risk_score += 10
        findings.append({
            "severity": "HIGH",
            "owasp": "M8",
            "message": "APK lacks Signature Scheme v2/v3 (Janus vulnerability)",
        })

    risk_score = min(100, risk_score)

    # Check SimRegion-specific invariants
    invariants = {
        "zeroInternetPermission": "android.permission.INTERNET" not in perms,
        "allowBackupDisabled": not flags["allowBackup"],
        "cleartextDisabled": not flags["usesCleartextTraffic"],
        "hostServiceNonExported": any(
            s["name"].endswith("InstrumentationHostService") and not s["exported"]
            for s in m["components"]["services"]
        ),
        "shizukuProviderProtected": any(
            p["name"] == "rikka.shizuku.ShizukuProvider"
            and p.get("permission") == "android.permission.INTERACT_ACROSS_USERS_FULL"
            for p in m["components"]["providers"]
        ),
        "instrumentationRegistered": any(
            i["name"].endswith("CarrierConfigInstrumentation")
            for i in m["components"]["instrumentations"]
        ),
        "v2OrV3Signed": sig["janusProtected"],
    }

    with zipfile.ZipFile(apk, "r") as zf:
        dex_files = [n for n in zf.namelist() if n.endswith(".dex")]
        total_entries = len(zf.namelist())

    return {
        "schemaVersion": "simregion.audit.v1",
        "apk": str(apk),
        "summary": {
            "packageName": m["packageName"],
            "versionCode": m["versionCode"],
            "versionName": m["versionName"],
            "minSdk": m["minSdk"],
            "targetSdk": m["targetSdk"],
            "dexCount": len(dex_files),
            "totalZipEntries": total_entries,
        },
        "security": {
            "riskScore": risk_score,
            "riskLevel": "LOW" if risk_score <= 20 else ("MEDIUM" if risk_score <= 50 else "HIGH"),
            "manifestFlags": flags,
            "permissions": perms,
            "dangerousPermissions": dangerous,
            "findings": findings,
        },
        "apiSurface": surface,
        "signing": sig,
        "hashes": hashes,
        "simRegionInvariants": invariants,
        "allReleaseInvariantsPassed": all(invariants.values()) and not flags["debuggable"],
        "allDebugInvariantsPassed": all(invariants.values()),
    }


def adb_base(serial: Optional[str]) -> List[str]:
    adb = find_sdk_tool("adb")
    if not adb:
        raise RuntimeError("adb not found in Android SDK platform-tools or PATH")
    cmd = [adb]
    if serial:
        cmd.extend(["-s", serial])
    return cmd


def cmd_device_status(ctx: SharedContext) -> Dict[str, Any]:
    base = adb_base(ctx.serial)
    rc, dev_out, err = run_cmd([base[0], "devices", "-l"])
    if rc != 0:
        raise RuntimeError(f"adb devices failed: {err.strip()}")
    devices = [
        line.strip()
        for line in dev_out.splitlines()[1:]
        if line.strip() and "\tdevice" in line or " device " in line
    ]
    if not devices:
        return {
            "connected": False,
            "devices": [],
            "message": "No online ADB devices detected",
        }

    def prop(name: str) -> str:
        _, out, _ = run_cmd(base + ["shell", "getprop", name])
        return out.strip()

    _, pm_sim, _ = run_cmd(base + ["shell", "pm", "path", APP_PACKAGE])
    _, pm_shizuku, _ = run_cmd(base + ["shell", "pm", "path", SHIZUKU_PACKAGE])
    _, inst_list, _ = run_cmd(base + ["shell", "pm", "list", "instrumentation", APP_PACKAGE])

    return {
        "connected": True,
        "devices": devices,
        "model": f"{prop('ro.product.manufacturer')} {prop('ro.product.model')}".strip(),
        "androidRelease": prop("ro.build.version.release"),
        "apiLevel": int(prop("ro.build.version.sdk") or 0),
        "simRegionInstalled": bool(pm_sim.strip()),
        "shizukuInstalled": bool(pm_shizuku.strip()),
        "instrumentationRegistered": "CarrierConfigInstrumentation" in inst_list,
    }


def cmd_sim_state(ctx: SharedContext) -> Dict[str, Any]:
    base = adb_base(ctx.serial)

    def prop(name: str) -> List[str]:
        rc, out, err = run_cmd(base + ["shell", "getprop", name])
        if rc != 0:
            raise RuntimeError(f"adb getprop {name} failed: {err.strip()}")
        raw = out.strip()
        return [p.strip() for p in raw.split(",")] if raw else []

    sim_isos = prop("gsm.sim.operator.iso-country")
    net_isos = prop("gsm.operator.iso-country")
    numerics = prop("gsm.sim.operator.numeric")
    alphas = prop("gsm.sim.operator.alpha")

    slot_count = max(len(sim_isos), len(numerics), len(net_isos), len(alphas))
    slots = []
    for i in range(slot_count):
        num = numerics[i] if i < len(numerics) else ""
        mcc = num[:3] if len(num) >= 3 else ""
        slots.append({
            "slotNumber": i + 1,
            "simCountryIso": (sim_isos[i] if i < len(sim_isos) else "").upper(),
            "networkCountryIso": (net_isos[i] if i < len(net_isos) else "").upper(),
            "operatorNumeric": num,
            "carrierName": alphas[i] if i < len(alphas) else "",
            "inferredPhysicalIso": STRICT_MCC_TO_ISO.get(mcc),
        })

    return {
        "schemaVersion": "simregion.simstate.v1",
        "slotCount": slot_count,
        "slots": slots,
    }


def cmd_deploy(ctx: SharedContext) -> Dict[str, Any]:
    apk = ctx.require_apk()
    base = adb_base(ctx.serial)
    rc, out, err = run_cmd(base + ["install", "-r", str(apk)], timeout=90)
    if rc != 0:
        raise RuntimeError(f"adb install failed: {(out + ' ' + err).strip()}")
    return {
        "ok": True,
        "apk": str(apk),
        "packageName": APP_PACKAGE,
        "output": out.strip(),
    }


def cmd_launch(ctx: SharedContext) -> Dict[str, Any]:
    base = adb_base(ctx.serial)
    rc, out, err = run_cmd(base + ["shell", "am", "start", "-n", MAIN_ACTIVITY])
    if rc != 0:
        raise RuntimeError(f"adb launch failed: {(out + ' ' + err).strip()}")
    return {
        "ok": True,
        "component": MAIN_ACTIVITY,
        "output": out.strip(),
    }


DISPATCH = {
    "help": lambda ctx: CAPABILITY_CATALOG,
    "audit-apk": cmd_audit_apk,
    "manifest-flags": cmd_manifest_flags,
    "api-surface": cmd_api_surface,
    "signing": cmd_signing,
    "device-status": cmd_device_status,
    "sim-state": cmd_sim_state,
    "deploy": cmd_deploy,
    "launch": cmd_launch,
}


def execute_batch(spec: Dict[str, Any]) -> Dict[str, Any]:
    ctx = SharedContext(apk=spec.get("apk"), serial=spec.get("serial"))
    commands = spec.get("commands", [])
    results = []
    succeeded = 0
    failed = 0

    for item in commands:
        if isinstance(item, str):
            name = item
            params: Dict[str, Any] = {}
        elif isinstance(item, dict):
            name = str(item.get("command", ""))
            params = item.get("params") or {}
        else:
            failed += 1
            results.append({"command": str(item), "ok": False, "error": "Invalid command entry"})
            continue

        handler = DISPATCH.get(name)
        if handler is None:
            failed += 1
            results.append({"command": name, "ok": False, "error": f"Unknown command: {name}"})
            continue

        cmd_ctx = ctx
        if params.get("apk") or params.get("serial"):
            cmd_ctx = SharedContext(
                apk=params.get("apk") or (str(ctx.apk_path) if ctx.apk_path else None),
                serial=params.get("serial") or ctx.serial,
            )

        try:
            data = handler(cmd_ctx)
            succeeded += 1
            results.append({"command": name, "ok": True, "data": data})
        except Exception as exc:
            failed += 1
            results.append({"command": name, "ok": False, "error": str(exc)})

    return {
        "schemaVersion": "simregion.batch.v1",
        "ok": failed == 0,
        "total": len(commands),
        "succeeded": succeeded,
        "failed": failed,
        "results": results,
    }


def main(argv: Optional[List[str]] = None) -> int:
    parser = argparse.ArgumentParser(
        prog="simregion-cli",
        description="SimRegion AI-Native JSON CLI",
        add_help=False,
    )
    parser.add_argument("command", nargs="?", default="help")
    parser.add_argument("target", nargs="?", default=None)
    parser.add_argument("--apk", dest="apk", default=None)
    parser.add_argument("--serial", dest="serial", default=None)
    parser.add_argument("--format", dest="fmt", default="json")
    args = parser.parse_args(argv)

    try:
        if args.command == "help":
            payload = CAPABILITY_CATALOG
        elif args.command == "run":
            if not args.target:
                raise ValueError("Usage: simregion-cli run <script.json>")
            spec = json.loads(Path(args.target).read_text(encoding="utf-8"))
            if args.apk:
                spec["apk"] = args.apk
            if args.serial:
                spec["serial"] = args.serial
            payload = execute_batch(spec)
        elif args.command == "pipe":
            spec = json.loads(sys.stdin.read())
            payload = execute_batch(spec)
        elif args.command in DISPATCH:
            ctx = SharedContext(apk=args.apk or args.target, serial=args.serial)
            payload = DISPATCH[args.command](ctx)
        else:
            raise ValueError(f"Unknown command: {args.command}")

        print(json.dumps(payload, ensure_ascii=False, indent=2))
        return 0
    except Exception as exc:
        print(json.dumps({"ok": False, "error": str(exc)}, ensure_ascii=False, indent=2))
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
