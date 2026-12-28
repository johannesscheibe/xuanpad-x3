import subprocess
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from x3 import release


class ReleaseTest(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.root = Path(folder.name)
        self.usb = self.root / "usb"
        self.usb.mkdir()
        self.old = self.usb / "X3-Plus.apk"
        self.old.write_bytes(b"old")
        self.new = self.root / "new.apk"
        self.new.write_bytes(b"new")

    def test_delivery_preserves_other_files(self):
        other = self.usb / "movie.mp4"
        other.write_bytes(b"video")
        release.install_file(self.new, self.usb)
        self.assertEqual(self.old.read_bytes(), b"new")
        self.assertEqual(other.read_bytes(), b"video")

    def test_bad_copy_keeps_previous_apk(self):
        with patch.object(release.filecmp, "cmp", return_value=False):
            with self.assertRaises(SystemExit):
                release.install_file(self.new, self.usb)
        self.assertEqual(self.old.read_bytes(), b"old")

    def test_version_and_certificate(self):
        with patch.object(release, "output", side_effect=[
                "package: name='de.lokal.plus' versionCode='5' versionName='0.5' platform",
                "Signer #1 certificate SHA-256 digest: " + "a" * 64]):
            self.assertEqual(release.check_apk(self.new, 5), "a" * 64)
        with patch.object(release, "output", return_value="package: name='other'"):
            with self.assertRaises(SystemExit):
                release.check_apk(self.new, 5)

    def test_repeated_build_rejects_replaced_certificate(self):
        (self.root / "X3-Plus-0.5.apk").write_bytes(b"replaced")
        with patch.object(release, "ARCHIVE", self.root), \
             patch.object(release, "output", side_effect=["", "x3-v0.5", "a"*64, "head", "head"]), \
             patch.object(release, "check_apk", return_value="b"*64), \
             patch.object(subprocess, "run") as run, patch("sys.argv", ["release.py", "--build-only"]):
            with self.assertRaisesRegex(SystemExit, "certificate mismatch"):
                release.main()
            run.assert_called_once_with(["git", "merge-base", "--is-ancestor", "x3-v0.5", "HEAD"], check=True)
