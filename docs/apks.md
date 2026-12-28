# Installed X3 system apps

Run `bash tools/vm-inspect.sh apks` with the [offline VM](firmware.md#offline-vm-on-apple-silicon)
and the December 20 export at `local/apks/APKs-1797771039141/`.
The host copies APKs and SHA256SUMS into a temporary uncompressed ZIP.
The guest checks each listed hash and compares filenames with manifest
package names. On December 28 all 97 files from 87 packages passed.
This covers the installed build, not the unopened contents of V1.158.

The script reads binary Android manifests and searches DEX, native libraries
and compiled resources for selected strings. It does not execute APK code
or verify signing certificates. Permission requests are not runtime grants.
A boot receiver declares interest in a broadcast. It may never run.
A hostname in code cannot identify the sender of a DNS query.

## Findings

All five packages below declare the shared user ID `android.uid.system`
and request INTERNET. The [device notes](x3.md) cover prior signing checks
and guest network observations.

| Package | Manifest and string evidence |
|---|---|
| `com.smart.adevice` | BootReceiver, AdService, CjtvService, overlay permission. The only APK matching either analyourtraffic.top or weatherokye.com contains both, plus yunyiyun.com. Neither of the first two appeared in the capture. |
| `com.smart.remote.control` | BootReceiver, RemoteControlService, Eclipse Paho MqttService and READ_LOGS. Only match for ottclub.com. Also contains yunyiyun.com. No evidence here of a successful remote session. |
| `com.smart.mware` | Declares services for screen capture, network state, USB, app updates, boot logo and screensaver. Contains update.zip and yunyiyun.com. The service names do not prove screen capture or transmission. |
| `com.define.shellservice` | ShellService. Requests package installation and deletion, secure settings writes, reboot and overlays. Requests boot permission but no matching BOOT_COMPLETED receiver appeared in this scan. |
| `com.google.android.core.services` | CoreService. Requests Wi-Fi changes and reboot. The name alone cannot establish provenance. No match for the four domain suffixes. |

## Hardware and setup

- `com.smart.setting` contains KeystoneManager, ManualKeystoneActivity and
  ProjectorDistortionCalculator class names, autofocus, update.zip and
  yunyiyun.com. Keep it available for projector settings.
- `com.smart.ai.graphics` declares MainReceiver for boot and contains
  autofocus and keystone strings. Other apps also contain these words.
  The scan cannot identify which process drives the motor.
- `com.smart.dmg` contains HDMIIn1Check and HDMIIn2Check identifiers,
  autofocus, install.img, update.zip and yunyiyun.com. The scan does
  not connect these filenames to the support PKG.
- `com.launcher` and `com.smart.wizard` also contain yunyiyun.com.
  Removing one ad component would leave several potential network clients.
- `com.hisilicon.bootwizard` requests WRITE_SECURE_SETTINGS and contains
  device_provisioned. The launcher and several Android packages contain
  the same setting. This does not explain the locked developer screen.
- No fancontrol string matched. Fan ownership remains unknown.

## Package references and test order

The second run matched literal dotted package names in lowercased DEX
bytes for eight targets. The arrows below describe text matches only.

- launcher → ai.graphics
- adevice → mware
- dmg → ai.graphics, mware, setting
- mware → dmg, setting
- setting → ai.graphics, dmg, mware

No other APK matched the dotted name of adevice, remote.control,
define.shellservice or google.android.core.services. Implicit intents,
native calls, dynamic names and system configuration can escape this check.

Keep the internet block. Establish a baseline with the assembled unit,
including cold start, local controls, HDMI, focus and keystone.
If Android offers reversible disable and re-enable controls, test adevice
alone first. Repeat the baseline and compare blocked DNS requests over
equal time windows. Restore it before testing remote.control, and only
test that package if an independent input method works. Stop on any
regression. Leave the mutually referenced apps and hardware candidates
enabled. No package state changed during this inspection.
