"""Run from the repository root in an interactive macOS terminal."""
import hashlib
import sys
import filecmp
import os
from pathlib import Path
import plistlib
import re
import shutil
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[1]
SDK = ROOT / "local/toolchain"
TOOLS = Path(os.getenv("ANDROID_BUILD_TOOLS", SDK / "android-14"))
JAVA = Path(os.environ.setdefault("JAVA_HOME", str(SDK / "amazon-corretto-17.jdk/Contents/Home")))
STORE = Path.home() / "Library/Application Support/X3 Plus/release.p12"
REPO = "johannesscheibe/xuanpad-x3"
USB = Path("/Volumes/SANDISK")


def output(*args):
    return subprocess.check_output(args, text=True).strip()


def version(tag):
    match = re.fullmatch(r"v(0|[1-9][0-9]{0,3})[.](0|[1-9][0-9]{0,2})[.](0|[1-9][0-9]{0,2})", tag)
    if not match:
        raise SystemExit("Expected vMAJOR.MINOR.PATCH")
    major, minor, patch = map(int, match.groups())
    code = major * 1_000_000 + minor * 1000 + patch
    if not 5000 <= code <= 2_100_000_000:
        raise SystemExit("Version outside supported range")
    return code, tag[1:]


def check_apk(apk, tag):
    code, name = version(tag)
    info = output(TOOLS / "aapt", "dump", "badging", apk)
    if not info.startswith(f"package: name='de.lokal.plus' versionCode='{code}' versionName='{name}' "):
        raise SystemExit("Unexpected package or version.")
    report = output(TOOLS / "apksigner", "verify", "--print-certs", apk)
    pins = re.findall(r"^Signer #\d+ certificate SHA-256 digest: ([0-9a-f]{64})$", report, re.M)
    if len(pins) != 1:
        raise SystemExit("Expected one signing certificate.")
    return pins[0]


def install_file(apk, folder):
    target = folder / "X3-Plus.apk"
    with tempfile.TemporaryDirectory(dir=folder) as temp:
        staged = Path(temp) / "X3-Plus.apk"
        shutil.copyfile(apk, staged)
        if not filecmp.cmp(apk, staged, shallow=False):
            raise SystemExit("USB verification failed. Previous APK retained.")
        staged.replace(target)


def disk():
    info = plistlib.loads(subprocess.check_output(["diskutil", "info", "-plist", USB]))
    if (info.get("MountPoint") != str(USB) or info.get("Internal") is not False
            or info.get("BusProtocol") != "USB" or info.get("VolumeName") != "SANDISK"):
        raise SystemExit("Expected an external USB volume named SANDISK.")
    return info["ParentWholeDisk"]


def verify_download(apk, tag, pin):
    expected = apk.with_suffix(".apk.sha256").read_text().split()[0]
    if hashlib.sha256(apk.read_bytes()).hexdigest() != expected:
        raise SystemExit("APK checksum mismatch.")
    if check_apk(apk, tag) != pin:
        raise SystemExit("Signing certificate mismatch.")


def main():
    os.chdir(ROOT)
    if sys.argv[1:] == ["--init"]:
        if STORE.exists():
            raise SystemExit("Keystore already exists. Use --setup to register it.")
        STORE.parent.mkdir(mode=0o700, parents=True, exist_ok=True)
        os.umask(0o077)
        subprocess.run([JAVA / "bin/keytool", "-genkeypair", "-alias", "x3", "-storetype",
                        "PKCS12", "-keystore", STORE, "-keyalg", "RSA", "-keysize", "3072",
                        "-validity", "15000", "-dname", "CN=X3 Plus"], check=True)
        print("Back up the keystore and password separately before --setup.")
        return
    if sys.argv[1:] == ["--setup"]:
        if not STORE.is_file():
            raise SystemExit("Restore your backup or use --init for first setup.")
        cert = subprocess.check_output([JAVA / "bin/keytool", "-exportcert", "-keystore",
                                        STORE, "-alias", "x3"])
        pin = hashlib.sha256(cert).hexdigest()
        pinfile = ROOT / "local/x3-certificate.sha256"
        if pinfile.exists() and pinfile.read_text().strip() != pin:
            raise SystemExit("Local certificate mismatch.")
        pinfile.write_text(pin + "\n")
        subprocess.run(["gh", "variable", "set", "X3_CERT_SHA256", "-R", REPO, "--body", pin], check=True)
        subprocess.run(["bash", "-o", "pipefail", "-c",
                        'base64 < "$1" | gh secret set X3_KEYSTORE_BASE64 -R "$2"',
                        "setup", STORE, REPO], check=True)
        print("Enter the same keystore password for GitHub when prompted.", flush=True)
        subprocess.run(["gh", "secret", "set", "X3_STORE_PASSWORD", "-R", REPO], check=True)
        return
    if sys.argv[1:]:
        raise SystemExit("Usage: python3 x3/release.py [--init | --setup]")
    device = disk()
    pin = (ROOT / "local/x3-certificate.sha256").read_text().strip()
    tag = output("gh", "release", "view", "-R", REPO, "--json", "tagName", "--jq", ".tagName")
    version(tag)
    with tempfile.TemporaryDirectory() as temp:
        apk = Path(temp) / "X3-Plus.apk"
        subprocess.run(["gh", "release", "download", tag, "-R", REPO, "--dir", temp,
                        "--pattern", "X3-Plus.apk", "--pattern", "X3-Plus.apk.sha256"], check=True)
        verify_download(apk, tag, pin)
        if disk() != device:
            raise SystemExit("USB device changed.")
        install_file(apk, USB)
    subprocess.run(["diskutil", "eject", device], check=True)
    print("X3 Plus", tag, "verified and copied.")


if __name__ == "__main__":
    main()
