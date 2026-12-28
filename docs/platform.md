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

## Who made the board?

The label identifies Shenzhen Youyoule as the projector manufacturer.
Searches for `EMB-HI352X3`, `EMB-HI352` and `HIT-TWJ21` with 主板
(mainboard), 投影仪 (projector) and 方案商 (design supplier) did not
identify the PCB designer. Treat EMB as part of the board code. The label
does not establish who maintains the firmware.

The [Youyoule RF report, FCC ID 2BBK2-S1, page 1](https://fcc.report/FCC-ID/2bbk2s1/6774485.pdf#page=1)
includes X3, X5 and S1 in a long model list. This gives model names to
check. The local notes record no matching FCC ID, and the list does not
tie those units to this PCB revision. No interchangeable model is confirmed.
Even matching PCB photos would leave the fitted memory, panel, focus
assembly, fan controller and firmware target to verify.

[Guangzhou Dingchang](https://enm.gzdcsmt.com/cn/sys-nd/2976.html)
describes a V352 Android projector development board with HDMI input
and LVDS. Its article does not identify the X3 PCB or even specify the
F suffix. [HiSilicon's Chinese product page](https://www.hisilicon.com/cn/products/smart-media/projector/hi3751v352f)
links to a general developer center. Neither page supplies an X3 SDK.

## What the public SDK can answer

The [Chinese OpenHarmony guide](https://github.com/openharmony/device_soc_hisilicon/blob/master/hi3751v350/README_zh.md)
uses V35X in its title but identifies the Phoenix TV board as V350.
The repository overview says V351. Neither identifies V352F. The guide
describes USB playback and LVDS on Phoenix. Its SDK layout explains
which deliverables to check in a proposed X3 port.

| Phoenix component | What to verify for the X3 |
|---|---|
| `sdk_linux/source` includes GPIO, I2C, regulators and media infrastructure | Matching kernel configuration, pin assignments and device drivers. A bus driver alone cannot tell us which command moves the lens. |
| `sdk_linux/include` exposes API headers | Matching ABI and working implementations for display, HDMI capture and audio routing |
| `sdk_linux/bin`, `sdk_linux/lib` and `gpu/lib` contain vendor binaries | CPU ABI, C library, kernel driver versions and permission to use and distribute each binary |

The guide specifies GPL terms for the source directory, Apache 2.0 for
headers and separate HiSilicon terms for the binaries. A kernel source
release alone would leave the user-space media stack unresolved.

The [Phoenix installation guide](https://github.com/openharmony/device_soc_hisilicon/blob/master/hi3751v350/docs/quickstart-standard-running-hi3751-burning.md)
calls for a mini-USB debug serial connection and network connectivity to
the development board. The X3 photos establish neither interface for this
purpose. [U-Boot's Poplar guide](https://docs.u-boot.org/en/v2024.07/board/hisilicon/poplar.html)
depends on a board loader and Arm Trusted Firmware for Hi3798C V200.
Neither procedure establishes an X3 boot path. Do not use either image.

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
   upgrade matrix. Require a release inventory and check for restore options.
   The smallest useful comparison checks the five flagged packages against
   the installed inventory. Rollback is unknown. Do not install V1.158.
2. **Owner Android.** First check a candidate BSP for this PCB, projector
   services, matching hardware interfaces, binary licenses and redistribution
   rights. Require a documented way to authorize the build.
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
until a board-specific boot path and safe cooling are documented.

## Decision for the original board

Start with the reversible [stock tests](plan.md#first-milestone). For a
replacement OS, pursue Android first. The smallest change would keep the
installed boot chain, kernel and vendor implementation if the OEM supports
separate system builds. Use the following criteria before any device test.

1. Match the PCB, fitted components and installed build to an OEM target.
   Require a documented installation method for that target. An OEM willing
   to sign an owner-built system could satisfy this condition. The OEM would
   retain control over future releases. A fixed OEM image alone only qualifies
   for the vendor image comparison.
2. Obtain the Android product configuration, partition sizes, ABI, vendor
   manifest and compatibility matrix. Check the proposed framework against
   the [Android VINTF contracts](https://source.android.com/docs/core/architecture/vintf).
   Identify which partition contains each projector service, its permissions,
   native libraries and SELinux rules. Compare the resulting package lists
   across all retained partitions. A system-only build cannot remove a
   service that starts from an unchanged vendor partition.
3. Require the documented cooling and light-source protections above,
   including behavior if Android fails to start. If a service owns cooling,
   require its startup dependencies and an independent failure cutoff.
   Stop if either is unknown. A restore image cannot prevent overheating.
4. Prefer a supported temporary boot. Recovery is optional. If the only
   supported method writes persistent storage and no restore path exists,
   record the risk of permanent loss and obtain the owner's decision before
   writing. If no owner build is supported, keep the stock system. Revisit
   Linux only with evidence for its own boot path and hardware interfaces.

## Draft for the projector manufacturer, unsent

Subject: XuanPad X3 主板版本确认及离线系统开发支持

您好！我希望保留投影仪原装硬件，在离线环境下播放本地视频，并保留遥控器、
HDMI 输入、对焦、梯形校正和安全散热功能。设备信息如下。

- 主板丝印 EMB-HI352X3-V01A-1241，第二行 2024-08-19-E
- 系统版本 HIT-TWJ21-V35.25.1.142，Android 9，Hi3751V352F_DMO-userdebug
- 内核 4.9.127_s5

请协助确认以下问题，或转交负责该主板和固件的方案商。

1. 该主板的设计厂商、实际芯片型号和硬件版本是什么？哪些型号使用相同的主板、
   屏幕、对焦组件和散热控制器？是否有硬件与固件版本对应表？
2. V1.158 是否适用于上述版本？压缩包 SHA-256 为
   `a7d28fef5292e14b8415bb78c7a6a21f0ecc6e7a38276eb4bee9b1116f3e5013`。
   请提供目标版本、更新说明、软件包清单及可用的原厂恢复方式。
   是否有无需联网或登录、不含广告和远程管理服务的官方固件？
3. 是否支持保留原厂引导程序、内核及 vendor 分区，仅替换自行编译的 Android
   system 镜像？是否提供厂商签名服务、临时启动方式或正式安装文档？
   是否支持在此主板上启动 Linux？
4. 能否提供对应的 BSP、内核源码及配置、设备树、Android 产品配置、分区表、
   VINTF 文件、驱动库和授权条款？请注明遥控器、USB 播放、屏幕、HDMI 输入及
   音频、对焦和梯形校正所需的驱动及系统服务。
5. 风扇和光源由独立控制器、内核还是 Android 服务控制？系统启动失败、风扇停转
   或温度传感器故障时，如何自动关闭光源？能否提供保护阈值、启动和关机时序，
   以及保持光源关闭的官方测试方法？

谢谢！
