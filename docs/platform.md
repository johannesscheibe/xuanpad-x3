# Android and Linux on the X3 mainboard

Keep the installed system for the [offline milestone](plan.md). As of
2026-12-28, the sources below identify no supported way to boot an owner
image or restore the installed build on this board. Cooling remains
unverified for every candidate. None qualifies as a standalone replacement.
This review used existing reports and public documentation only.

## What matches the hardware

The [board photos and Android report](x3.md) identify PCB
`EMB-HI352X3-V01A-1241`, second line `2024-08-19-E`, build
`Hi3751V352F_DMO-userdebug`, 32-bit Android 9 and kernel `4.9.127_s5`.
The heat sink hides the chip marking. Treat V352F as the working assumption.

- [HiSilicon's V352F specification](https://www.hisilicon.com/en/products/smart-media/projector/hi3751v352f)
  lists Cortex-A53 cores, Mali-450 MP2, H.264 and H.265 decoding, HDMI
  receivers, autofocus and keystone correction. The 64-bit CPU does not
  establish the firmware ABI. The specification gives no X3 panel timing,
  motor wiring or fan policy.
- [Huidu HD-352C](https://www.huidu.cn/CnProduct/index128.html) pairs the
  same chip with Android 9 and HDMI input on a different board.
  [OpenHarmony's HiSilicon tree](https://github.com/openharmony/device_soc_hisilicon)
  lists a `hi3751v350` directory and names V351 for HiSpark Phoenix.
  Neither source documents an X3 board support package (BSP), the kernel
  configuration, drivers and board description needed to build for this PCB.
- Linux 6.12 lists no X3 or Hi3751V352F device tree in its HiSilicon
  [Arm](https://raw.githubusercontent.com/torvalds/linux/v6.12/arch/arm/boot/dts/hisilicon/Makefile)
  or [Arm64](https://raw.githubusercontent.com/torvalds/linux/v6.12/arch/arm64/boot/dts/hisilicon/Makefile)
  build lists. Poplar uses Hi3798CV200. This check covers one upstream
  release. Individual drivers or private vendor trees may exist.

## Installation and recovery

The [XuanPad X3 listing](https://xuanpadtech.com/products/xuanpad-x3)
offers no board-specific firmware or recovery download. Searches for the
PCB identifier, HIT-TWJ21 and X3 V1.158 found no public release manifest,
clean image or matching factory restore image.

The [installed menu](x3.md#firmware) offers OTA and local USB updates.
Support separately described an automatic USB update at power-on.
Keep the update stick out during baseline tests. The [V1.158 report](firmware.md)
records MTK markers of uncertain meaning and no readable target build.
The archive checksum identifies the file. It cannot establish compatibility,
service removal or downgrade support. The APK references to `update.zip`
and `install.img` do not identify a format accepted for owner builds.

For Android, [AOSP's generic system image guide](https://source.android.com/docs/core/tests/vts/gsi)
describes testing against vendor interfaces. Its fastboot procedure requires
a device that supports unlocking. The reports establish neither compatible
Treble interfaces nor a supported unlock and fastboot path. The userdebug
label gives no evidence of either. A generic system image also leaves the
vendor implementation in place. For Linux, no reviewed source documents
an alternate boot target, kernel handoff or external boot medium for this
PCB. Automatic USB update gives no evidence of temporary USB boot.

## Evidence for standalone operation

Each cell rates the proposed system on this PCB. Inferred means a plausible
path if the vendor components survive. No result below was observed or
documented for this board under a replacement system.

| Function | V1.158 | Owner Android with matching BSP | Linux |
|---|---|---|---|
| Local USB playback | Unknown | Inferred with vendor codecs, USB host, display and audio | Unknown. Need USB, display, audio and adequate decode performance |
| HDMI input | Unknown | Inferred with vendor input service and receiver driver | Unknown. Need receiver routing to panel and audio |
| Focus | Unknown | Inferred with vendor controls and motor driver | Unknown. Motor limits and sensor interface missing |
| Keystone | Unknown | Inferred with vendor geometry controls | Unknown. Need geometry processing for both local video and HDMI |
| Cooling | Unknown | Unknown | Unknown |

The [installed APK inventory](apks.md#hardware-and-setup) links HDMI names
to `com.smart.dmg` and focus and keystone names to settings and graphics
apps. Those references motivate the Android estimates. They do not identify
driver APIs. The fan could depend on an independent controller, firmware,
the kernel or a service. Before powering the light source under a new OS,
require evidence of fan startup, temperature monitoring and safe shutdown
on sensor or fan failure, including during boot and recovery.

## Minimum prototypes and decision tests

1. **Vendor image.** First match the [archive SHA-256](x3.md#firmware),
   PCB revision and installed `HIT-TWJ21-V35.25.1.142` to a published
   upgrade matrix. Require a release inventory and documented restore path.
   The smallest useful comparison checks the five flagged packages against
   the installed inventory. Rollback is unknown. Do not install V1.158.
2. **Owner Android.** First check a candidate BSP for this PCB, projector
   services, matching hardware interfaces, binary licenses and redistribution
   rights. Require a documented way to authorize the build and recover stock.
   Build offline with a local launcher, USB player and remote settings.
   Keep the projector services until their dependencies are known. Check
   the build against the vendor interface manifest. An offline build leaves
   the unit unchanged. On-device rollback remains unknown.
3. **Linux.** First require an X3 board description, thermal control
   documentation and a supported temporary boot path. The smallest prototype
   would use a RAM filesystem, read-only internal storage and a console to
   verify sensors and fan control with the lamp off. Require a documented
   way to keep it off. Only then add panel output, remote and USB playback.
   Verify return to stock after power cycling before considering persistence.
   Temporary boot and return to stock are both unproven.

After those checks, each candidate still needs the [cold boot and offline
tests](plan.md#first-milestone) with the assembled unit and remote. Test
HDMI separately from local playback. Check focus and keystone on both.

## Potential owner control

| Area | Vendor image | Owner Android | Linux |
|---|---|---|---|
| Boot | Vendor path | Owner authorization unknown | Kernel selection unknown |
| OS updates | Vendor releases | Owner builds within BSP limits | Owner kernel and filesystem if boot supported |
| Privileges | Unknown | Owner sets Android policy | Owner sets administrative access |
| Background services | Inventory unknown | Owner selects apps, vendor dependencies remain | Owner selects startup services |
| Radios | Settings unknown | Vendor driver controls if available | Can omit drivers, power state unknown |
| Hardware | Vendor implementation | Limited by supplied interfaces | Direct control only for documented devices with drivers |

Linux offers the most potential control over startup and services. Android
has the stronger lead for preserving projector functions because the installed
system already contains related apps. Confidence in either port is low.
Confidence in V1.158 as a cleaner system is also low because its package
inventory is unknown. Keep the [research order](plan.md#initial-research-order)
until a board-specific boot, cooling and recovery path is documented.
