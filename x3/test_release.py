import hashlib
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
                "package: name='de.lokal.plus' versionCode='5000' versionName='0.5.0' platform",
                "Signer #1 certificate SHA-256 digest: " + "a" * 64]):
            self.assertEqual(release.check_apk(self.new, "v0.5.0"), "a" * 64)
        with patch.object(release, "output", return_value="package: name='other'"):
            with self.assertRaises(SystemExit):
                release.check_apk(self.new, "v0.5.0")

    def test_release_numbers(self):
        self.assertEqual(release.version("v0.5.0"), (5000, "0.5.0"))
        self.assertEqual(release.version("v0.5.1"), (5001, "0.5.1"))
        self.assertEqual(release.version("v1.0.0"), (1000000, "1.0.0"))
        for bad in ["v0.4.0", "v0.5", "v0.05.0", "v1.0.1000", "v1.2.3-beta"]:
            with self.assertRaises(SystemExit):
                release.version(bad)

    def test_rejects_replaced_certificate_and_corrupt_download(self):
        checksum = self.new.with_suffix(".apk.sha256")
        checksum.write_text(hashlib.sha256(self.new.read_bytes()).hexdigest())
        with patch.object(release, "check_apk", return_value="b"*64):
            with self.assertRaisesRegex(SystemExit, "certificate mismatch"):
                release.verify_download(self.new, "v0.5.0", "a"*64)
            self.new.write_bytes(b"corrupted")
            with self.assertRaisesRegex(SystemExit, "checksum mismatch"):
                release.verify_download(self.new, "v0.5.0", "b"*64)
