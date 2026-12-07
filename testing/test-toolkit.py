"""Exercise PowerShell routing with a fake ADB executable on POSIX hosts."""
import json
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import unittest

SCRIPT = Path(__file__).resolve().parents[1] / "scripts" / "device.ps1"


class ToolkitTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name)
        adb = self.root / "platform-tools" / "adb.exe"
        adb.parent.mkdir()
        adb.write_text("""#!/usr/bin/env python3
import json, os, sys
from pathlib import Path
args=sys.argv[1:]
with open('calls','a') as log: print(json.dumps(args),file=log)
if args == ['devices']: print(os.environ['DEVICE_LIST'])
elif 'screencap' in args: sys.stdout.buffer.write(bytes.fromhex('89504e470d0a1a0a')+b'fixture')
elif 'logcat' in args: print('test crash')
""")
        adb.chmod(0o755)
        self.env = dict(os.environ, ANDROID_HOME=str(self.root), DEVICE_LIST="abc\tdevice")

    def action(self, name, response="", *args):
        return subprocess.run([shutil.which("pwsh"), "-NoProfile", "-File", str(SCRIPT),
                               "-Action", name, *args], cwd=self.root, env=self.env,
                              input=response, capture_output=True, text=True)

    def calls(self):
        return [json.loads(line) for line in (self.root/"calls").read_text().splitlines()]

    def test_requires_one_authorized_target(self):
        for devices in ("", "abc\tunauthorized", "abc\tdevice\nxyz\tdevice"):
            self.env["DEVICE_LIST"] = devices
            self.assertNotEqual(self.action("Info").returncode, 0)
        self.assertEqual(self.calls(), [["devices"]] * 3)

    def test_binary_screenshot_and_log_export(self):
        self.assertEqual(self.action("Screenshot").returncode, 0)
        self.assertEqual(next(self.root.glob("*.png")).read_bytes(), bytes.fromhex("89504e470d0a1a0a")+b"fixture")
        self.assertEqual(self.action("Crash", "EXPORT\n").returncode, 0)
        self.assertIn("test crash", next(self.root.glob("*.txt")).read_text(encoding="utf-8-sig"))

    def test_uninstall_requires_exact_consent(self):
        self.assertEqual(self.action("Uninstall", "no\n").returncode, 0)
        self.assertEqual(self.calls(), [["devices"]])
        self.assertEqual(self.action("Uninstall", "REMOVE\n").returncode, 0)
        self.assertEqual(self.calls()[-1], ["-s","abc","uninstall","org.aalupaat.home"])

    def test_install_path_with_spaces(self):
        apk = self.root / "a file.apk"
        apk.write_bytes(b"fixture")
        self.assertEqual(self.action("Install", "INSTALL\n","-Apk",str(apk)).returncode, 0)
        self.assertEqual(self.calls()[-1], ["-s","abc","install","-r",str(apk)])


if __name__ == "__main__":
    unittest.main()
