"""Regression fixtures for the installable APK gates. No credentials or device required."""
import hashlib
import io
from pathlib import Path
import struct
import tempfile
import unittest
from unittest.mock import patch
import zipfile

from android.check_native import audit
from android.tests.test_verify_apk import elf
from android.verify_apk import verify_apk, verify_runtime


def packed(files):
    output = io.BytesIO()
    with zipfile.ZipFile(output, "w") as archive:
        for name, data in files.items():
            archive.writestr(name, data)
    return output.getvalue()


def fixture(apk, extra=None, omit=None):
    files = {name: b"test" for name in (
        "server.js", "entry.cjs", "android-symlinks.json", "cert.pem", "LICENSE",
        "android-notices/SOURCES.txt", "android-notices/termux-lock.json",
    ) if name != omit}
    runtime = packed(files)
    apk.write_bytes(packed({
        "assets/server.zip": runtime,
        "assets/runtime-id.txt": hashlib.sha256(runtime).hexdigest().encode(),
        "res/drawable-nodpi-v4/app_icon.png": b"test",
        "lib/arm64-v8a/libnode.so": elf(),
        "lib/arm64-v8a/liblh_canvas.so": elf(),
        "lib/arm64-v8a/liblh_resvg.so": elf(),
        **(extra or {}),
    }))


class Api31Tests(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.apk = Path(folder.name) / "fixture.apk"

    def test_complete_fixture_and_foreign_abi(self):
        fixture(self.apk)
        self.assertEqual(verify_apk(str(self.apk), "test.app"), self.apk.stat().st_size)
        fixture(self.apk, {"lib/x86_64/libnode.so": elf(machine=62)})
        with self.assertRaisesRegex(ValueError, "unexpected ABI"):
            verify_apk(str(self.apk), "test.app")

    def test_rejects_incomplete_and_mismatched_runtime(self):
        fixture(self.apk, omit="entry.cjs")
        with self.assertRaisesRegex(ValueError, "entry.cjs"):
            verify_apk(str(self.apk), "test.app")
        fixture(self.apk, {"assets/runtime-id.txt": b"0" * 64})
        with self.assertRaisesRegex(ValueError, "runtime-id"):
            verify_apk(str(self.apk), "test.app")

    def test_private_traversal_and_native_files(self):
        for name in ("nested/chatgpt-credentials.json.bak", ".env.local", "profile/settings.json",
                     "../server.js", "/server.js", "modules/binary.node"):
            with self.subTest(name=name):
                data = packed({name: b"test"})
                with self.assertRaises(ValueError):
                    verify_runtime(data, hashlib.sha256(data).hexdigest().encode())

    def test_rejects_newer_ndk_note(self):
        note = struct.pack("<III8sI", 8, 4, 1, b"Android\0", 32)
        fixture(self.apk, {"lib/arm64-v8a/liblh_canvas.so": elf() + note})
        with patch("android.check_native.readelf", return_value=""):
            with self.assertRaisesRegex(ValueError, "API 32"):
                audit(self.apk, "unused")

    def test_missing_library_and_undefined_strong_symbol(self):
        fixture(self.apk)
        with patch("android.check_native.readelf", return_value="(NEEDED) Shared library: [missing.so]"):
            with self.assertRaisesRegex(ValueError, "missing dependencies"):
                audit(self.apk, "unused")
        with patch("android.check_native.readelf", return_value="4: 0 0 FUNC GLOBAL DEFAULT UND missing@LIBC"):
            with self.assertRaisesRegex(ValueError, "unresolved.*missing"):
                audit(self.apk, "unused")
