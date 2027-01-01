# XuanPad X3

The goal is full owner control of the XuanPad X3 projector, preferably on
the original hardware. That means choosing what boots, which services run,
and how to install updates and recover the system. The projector must still
handle HDMI, focus and image correction, and protect itself from overheating.

X3 Plus is the first milestone. It gives the owner an offline start screen
for USB playback, HDMI and picture settings. The original firmware still
controls system startup, privileged services and the projection hardware.

## Project status

### Control gained

- [x] Play video from USB with sound, pause and seek. Use the remote to open HDMI and the projector's picture controls. [Device tests](docs/home.md)
- [x] Start X3 Plus automatically after power-on using the projector's startup picker. Return to X3 Plus with the Home button while the app is running. [Startup and Home behavior](docs/home.md)
- [x] Identify the mainboard and Android build, inspect exported system apps, and trace the developer-options block to an incomplete device setup flag. [Device notes](docs/x3.md) · [APK analysis](docs/apks.md)
- [x] Build and sign X3 Plus releases independently of the projector vendor. Install 0.6.0 over 0.5.0 through the USB file manager. The release includes a USB update button and a diagnosis menu. [Release guide](docs/releases.md) · [X3 Plus 0.6.0](https://github.com/johannesscheibe/xuanpad-x3/releases/tag/v0.6.0)

### Steps toward full control

- [ ] **Control daily operation on stock firmware.** Complete the offline cold-start test, check which vendor apps Android can disable and restore, and test the built-in updater and diagnosis export. [Offline checklist](docs/offline.md) · [Diagnosis controls](docs/home.md#diagnose-in-x3-plus-06)
- [ ] **Control Android Home and service settings.** Find a supported administration path and test whether Android can keep X3 Plus as its default Home app. Wi-Fi ADB refused the connection on port 5555. USB device mode remains unverified.
- [ ] **Verify the firmware and recovery path.** Confirm which board the manufacturer's V1.158 package targets, whether it fixes the setup flag, and how to recover from a failed update. The package has not been installed. [Firmware analysis](docs/firmware.md)
- [ ] **Run an owner-managed system on the original board.** Establish a supported boot and installation path for Android or Linux. Verify display output, HDMI input, focus, image correction, cooling and light-source shutdown. [System options](docs/plan.md#research-priorities-for-system-ownership)
- [ ] **Evaluate a replacement controller as a fallback.** Identify the panel and optics interfaces and verify independent thermal protection before choosing parts. [Controller research](docs/controller.md)

## X3 Plus

[X3 Plus](x3/) is an offline start screen for the projector's remote.
In [0.8.0](docs/home.md#x3-plus-080), X3 plays USB videos, switches to HDMI
and adjusts optical focus directly. The projector still uses the vendor
dialog for keystone correction. The USB updater requests storage read access and permission to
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
and publication as a GitHub Release. Follow the [release guide](docs/releases.md)
to set up signing. Run `python3 x3/release.py` to verify the latest release,
copy it to SANDISK and eject the stick.

Build the separate startup picker with
`bash tools/build.sh bootmenu`. Before uninstalling the active startup app,
use X3 Startmenü to select **Default Launcher**.

## Project tools

The repository contains original tools and reviewed findings. Keep firmware
downloads, vendor APKs, support emails, packet captures and raw diagnostics
in a separate local archive. Record artifact provenance and checksums in
the documentation once reviewed.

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
