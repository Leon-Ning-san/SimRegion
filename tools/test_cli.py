#!/usr/bin/env python3
"""Automated unit & integration tests for SimRegion AI-Native JSON CLI."""

import json
import subprocess
import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
CLI = ROOT / "tools" / "simregion-cli.py"
DEBUG_APK = ROOT / "app" / "build" / "outputs" / "apk" / "debug" / "app-debug.apk"


def run_cli(*args: str, stdin_text: str | None = None) -> tuple[int, dict]:
    proc = subprocess.run(
        [sys.executable, str(CLI), *args],
        input=stdin_text,
        capture_output=True,
        text=True,
        encoding="utf-8",
        timeout=30,
    )
    return proc.returncode, json.loads(proc.stdout)


class SimRegionCliTest(unittest.TestCase):
    def test_help_catalog_schema(self):
        rc, data = run_cli("help", "--format=json")
        self.assertEqual(rc, 0)
        self.assertEqual(data["schemaVersion"], "simregion.cli.catalog.v1")
        names = {c["name"] for c in data["commands"]}
        for expected in ("help", "audit-apk", "manifest-flags", "api-surface", "signing", "run", "pipe"):
            self.assertIn(expected, names)

    def test_debug_apk_audit_and_invariants(self):
        self.assertTrue(DEBUG_APK.is_file(), f"Missing {DEBUG_APK}")
        rc, data = run_cli("audit-apk", "--apk", str(DEBUG_APK))
        self.assertEqual(rc, 0)
        self.assertEqual(data["summary"]["packageName"], "dev.simregion.app")
        self.assertEqual(data["summary"]["minSdk"], 26)
        self.assertEqual(data["summary"]["targetSdk"], 36)
        self.assertTrue(data["allDebugInvariantsPassed"])
        self.assertTrue(data["simRegionInvariants"]["zeroInternetPermission"])
        self.assertTrue(data["simRegionInvariants"]["allowBackupDisabled"])
        self.assertTrue(data["simRegionInvariants"]["hostServiceNonExported"])
        self.assertTrue(data["simRegionInvariants"]["shizukuProviderProtected"])
        self.assertTrue(data["simRegionInvariants"]["instrumentationRegistered"])
        self.assertTrue(data["signing"]["v2Signing"])

    def test_pipe_batch_error_isolation(self):
        payload = json.dumps({
            "apk": str(DEBUG_APK),
            "commands": ["manifest-flags", "nonexistent-cmd", "signing"],
        })
        rc, data = run_cli("pipe", stdin_text=payload)
        self.assertEqual(rc, 0)
        self.assertEqual(data["total"], 3)
        self.assertEqual(data["succeeded"], 2)
        self.assertEqual(data["failed"], 1)
        self.assertTrue(data["results"][0]["ok"])
        self.assertFalse(data["results"][1]["ok"])
        self.assertTrue(data["results"][2]["ok"])

    def test_run_audit_script(self):
        rc, data = run_cli(
            "run",
            str(ROOT / "skills" / "simregion-audit" / "scripts" / "audit.json"),
            "--apk",
            str(DEBUG_APK),
        )
        self.assertEqual(rc, 0)
        self.assertTrue(data["ok"])
        self.assertEqual(data["succeeded"], 4)


if __name__ == "__main__":
    unittest.main()
