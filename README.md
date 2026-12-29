# XuanPad X3

Independent project for diagnostics, offline operation, and firmware documentation for the XuanPad X3 projector.

The repository is for original tools and reviewed findings. Keep firmware downloads, vendor APKs, support emails, packet captures, and raw diagnostics in a separate local archive. Record artifact provenance and checksums in the documentation once reviewed.

## X3 Plus

[X3 Plus](x3/) is an offline start screen for the projector's remote.
It opens the installed USB browser, HDMI source selector and projector
settings. The USB updater requests storage read access and permission to
open the Android installer. X3 Plus has no internet permission. The vendor apps it opens
retain their own permissions, so network isolation is a separate step.

![X3 Plus 0.4 with USB selected and all nine remote controls visible](docs/screenshots/x3-plus-0.4/usb.png)

Version 0.4 puts USB and HDMI above seven controls. Move the focus with
the arrow keys to see what each tile does. Press OK to select it.
The [screenshots and remote guide](docs/home.md#x3-plus-04) show the
rendered interface at 1280 × 720. The owner tested 0.4 on the X3 and
reported that all functions worked. The [projection photo](docs/screenshots/x3-plus-0.4/projector.jpg)
shows the picture mode tile selected.

On the X3, we verified USB playback with audio, pause and seeking in
X3 Home. The vendor's startup picker launched X3 Launcher directly after
the boot animation. X3 Plus added HDMI selection and automatic return
after pressing Home. With the delay set to 100 ms in 0.2, the stock menu
was no longer visible during normal use. One HDMI test returned to the
stock menu. We could not reproduce it at either 100 or 450 ms.

The firmware still handles Home. X3 Plus listens for the Home signal and
brings itself forward while its activity is alive. Keep the stock launcher
enabled. See the [device tests and recovery steps](docs/home.md).

[GitHub Actions](.github/workflows/x3.yml) tests and builds X3 Plus on
main and pull requests. A version tag such as `v0.5.0` triggers signing
and publication in the private repository. Follow the [release guide](docs/releases.md)
to set up signing. Run `python3 x3/release.py` to verify the latest release,
copy it to SANDISK and eject the stick.

Build the separate startup picker with
`bash tools/build.sh bootmenu`. Before uninstalling the active startup app,
use X3 Startmenü to select **Default Launcher**.

## Project tools

- `tools/diagnostics` reports Android setup status, visible packages, and permissions.
- `tools/apk-export` copies readable system APKs and records SHA-256 checksums.
- `tools/hardware` reports hardware identifiers exposed to Android apps.
- `tools/home` opens the installed USB browser and projector settings.
  See the [X3 Home test guide](docs/home.md).
- `tools/launcher` tests registration as an Android Home candidate.
- `tools/homecheck` lists Home candidates and the resolved target.
- `tools/bootmenu` opens the vendor's startup picker.
- `tools/timing` measures startup through the first draw.

Build on macOS with JDK 17, Android API 28, Android Build Tools 34 and `zip`.
Run `bash tools/build.sh` with the tool directory name as its argument.
The output is under `build/`.

The script uses the SDK and JDK under `local/toolchain/` by default. You can
override these paths with `JAVA_HOME`, `ANDROID_PLATFORM_JAR`, and
`ANDROID_BUILD_TOOLS`. Development builds with `bash tools/build.sh plus` produce
`build/plus/X3-Plus-dev.apk` using a temporary signing key. Keep these
builds off the release device. Android requires uninstalling an earlier build before installing a
new build signed with a different key.

See [device notes](docs/x3.md) for the observed configuration, network findings,
and firmware information.
See the [offline target and research plan](docs/plan.md) for priorities,
test criteria and ownership of parallel work.
