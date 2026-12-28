"""Run from the repository root in an interactive macOS terminal."""
import argparse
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
ARCHIVE = ROOT / "build/releases"
USB = Path("/Volumes/SANDISK")


def output(*args):
    return subprocess.check_output(args, text=True).strip()


def check_apk(apk, code):
    info = output(TOOLS / "aapt", "dump", "badging", apk)
    if not info.startswith(f"package: name='de.lokal.plus' versionCode='{code}' versionName='0.{code}' "):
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


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--init", action="store_true", help="create the signing key once")
    parser.add_argument("--build-only", action="store_true", help="skip USB delivery")
    args = parser.parse_args()
    os.chdir(ROOT)
    if args.init:
        if args.build_only or STORE.exists() or output("git", "tag", "-l", "x3-v*"):
            raise SystemExit("Initialization requires a new installation without release tags.")
        STORE.parent.mkdir(mode=0o700, parents=True, exist_ok=True)
        os.umask(0o077)
        subprocess.run([JAVA / "bin/keytool", "-genkeypair", "-alias", "x3", "-storetype",
                        "PKCS12", "-keystore", STORE, "-keyalg", "RSA", "-keysize", "3072",
                        "-validity", "15000", "-dname", "CN=X3 Plus"], check=True)
        print("Back up the keystore and password separately before releasing.")
        return

    if output("git", "status", "--porcelain"):
        raise SystemExit("Commit changes before releasing.")
    device = None if args.build_only else disk()
    tags = output("git", "tag", "--list", "x3-v0.*", "--sort=-version:refname").splitlines()
    last = tags[0] if tags else None
    previous = int(last.split(".")[-1]) if last else 4
    pin = output("git", "tag", "-l", last, "--format=%(contents:subject)") if last else None
    if last:
        subprocess.run(["git", "merge-base", "--is-ancestor", last, "HEAD"], check=True)
    same = last and output("git", "rev-list", "-1", last) == output("git", "rev-parse", "HEAD")
    code = previous if same else previous + 1
    tag = f"x3-v0.{code}"
    ARCHIVE.mkdir(parents=True, exist_ok=True)
    apk = ARCHIVE / f"X3-Plus-0.{code}.apk"
    if same and apk.exists():
        if check_apk(apk, code) != pin:
            raise SystemExit("Archived APK certificate mismatch.")
    else:
        if not STORE.is_file():
            raise SystemExit("Missing keystore. Restore your backup or use --init for first setup.")
        with tempfile.TemporaryDirectory(dir=ARCHIVE) as temp:
            path = Path(temp)
            subprocess.run(["bash", "tools/build.sh", "plus", "--unsigned", path, str(code)], check=True)
            signed = path / "signed.apk"
            subprocess.run([TOOLS / "apksigner", "sign", "--ks", STORE, "--ks-key-alias",
                            "x3", "--out", signed, path / "aligned.apk"], check=True)
            fingerprint = check_apk(signed, code)
            if last and fingerprint != pin:
                raise SystemExit("Signing certificate changed. Release stopped.")
            if not same:
                subprocess.run(["git", "tag", "-a", tag, "-m", fingerprint], check=True)
            signed.replace(apk)
    print(apk)
    if device:
        if disk() != device:
            raise SystemExit("USB device changed.")
        install_file(apk, USB)
        subprocess.run(["diskutil", "eject", device], check=True)


if __name__ == "__main__":
    main()
