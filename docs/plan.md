# X3 offline target and research plan

Decision on 2026-12-28. Start with a standalone offline projector using
the installed firmware. In parallel, investigate how much of the system
the owner can ultimately control. Effort matters for the first step only.
The [hardware](x3.md), [APK inventory](apks.md) and [USB package](firmware.md)
describe different evidence. No cleanup or firmware change has been tested.

## First milestone

Use the assembled projector, its remote and local media. No external
computer, account or network should be required. Keep HDMI available as
an optional input. A guest network with blocked internet was useful for
measurement but still provides a local connection.

1. Record the current settings and test a cold boot, local navigation,
   USB playback, focus, keystone, HDMI, fan behavior and shutdown.
2. Disconnect Ethernet if present, forget saved Wi-Fi networks and switch
   Wi-Fi off. Check whether the remote needs Bluetooth before disabling it.
   Keep the router block as a precaution. Repeat the checks after reboot.
3. Use reversible settings first. Follow the [APK test order](apks.md#package-references-and-test-order)
   only if the device offers both disable and restore. Change one item at a
   time. Record observed results, unsolicited ads, prompts and regressions.
   Restore the previous state on failure. Stop on abnormal cooling.
4. Repeat the standalone checks after power cycling. Record any missing
   test as unknown. Distinguish no connection from no attempted traffic.
   Offline operation alone cannot establish that telemetry code is absent.

## Decision after the December 28 review

Prefer the original hardware. Separate the next executable experiment from
the long-term goal of controlling the operating system. No proposed OS or
board replacement has demonstrated standalone operation and safe cooling.
The owner accepts a possible loss of the device. Stock recovery is optional.

### First experiment without purchases

After the [offline checks](offline.md), use the existing remote to open the
USB browser, play a known clip, return, open projection settings and return
again. Test HDMI with the source key separately. Record what works without
the original launcher's shortcuts. If these steps already meet the daily
need, a custom menu adds convenience only.

The smallest useful software prototype is an ordinary Android 9 app with
two actions, USB media and projector settings. Use the [manifest results](android.md)
and PackageManager launch intents for `com.hisilicon.explorer` and
`com.smart.setting`. No network permission, boot receiver, service, HOME
filter or device administration. Keep the stock software enabled. Confirm
that each action works from this app, Back returns to it, Home still reaches
the stock menu and the remote can uninstall the prototype. Repeat after a
cold start. A manifest entry alone does not pass the test.

Do not promote the app to Home until an independent route back is proven.
Both launch targets are enabled and exported without a manifest permission.
Runtime checks remain possible. The [fan scan](android.md#hardware-evidence)
found three direct reads in dmg self-tests and no direct writes through
the two named methods in the three packages. Cooling ownership remains
unknown. Leave dmg, mware, setting and the existing graphics services intact.

The stock settings manifest routes Home selection to EmptyStubActivity.
Do not reset for Device Owner. The reported setup state and missing evidence
of a provisioning path make it a poor bet. Neither approach grants root.

### Research priorities for system ownership

1. **Owner Android on the original PCB.** Best first inquiry for preserving
   projection. Use the [unsent OEM draft](platform.md#draft-for-the-projector-manufacturer-unsent)
   to establish whether a custom system can retain compatible vendor drivers
   and get installed. Vendor signing of every release limits independence.
   A fixed vendor image is a separate option with less control.
2. **Linux on the original PCB.** Prefer this for OS control if a supported
   boot path, board description and working drivers emerge. Require evidence
   of safe cooling and light shutdown before hardware trials. A related
   OpenHarmony target does not meet these conditions.
3. **Replacement controller.** Greatest independence from the X3 software.
   Defer purchases until panel identity, timing, focus and independent thermal
   protection are known. Check correction of external HDMI separately from
   player-side video transforms. See the [bench concept](controller.md).
4. **Internal HDMI player.** A playback fallback only. Run the
   [HDMI checks](controller.md) with an existing source before buying parts.
   The original Android still boots and controls projection. Skip this path
   if the local USB player already meets the need.

## Initial research order

Ranked by current evidence for a working system. This is a starting
order for investigation. The final ranking prioritizes owner control.

| Priority | Design | Control gained | Key unknown |
|---|---|---|---|
| 1 | Stock Android with reversible restrictions | Network and optional apps | Which settings persist and which apps can be disabled? |
| 2 | Local launcher on stock drivers | Home screen and local source selection | Can it remain the default and invoke projector settings offline? Background services remain. |
| 3 | Owner-built Android using a supported board package | System image and service selection | Matching drivers, redistribution terms and supported installation path |
| 4 | Linux on the original board | OS and startup policy | Boot support, HDMI input, display, focus and thermal management |
| 5 | Replacement controller with original optics | Independence from the original OS and board | Panel identity, timing, light source, cooling and focus control |

An official clean image could simplify step one. Its contents and owner
permissions need verification. A separate HDMI computer remains a fallback
outside the standalone goal.

## Parallel work

Use the same checkout so the VM and ignored local exports stay available.
Each thread owns one new report below. Commit only that path with
`git commit --only -- <path>`. Do not switch branches or stage other work.
The coordinating thread owns shared notes, scripts, device tests and the
final comparison. Record proposed changes to shared files in the report.

| Report | Scope |
|---|---|
| `docs/offline.md` | Stock controls, baseline, rollback and test sheet |
| `docs/android.md` | APK dependencies, local launcher and hardware controls on stock Android |
| `docs/platform.md` | Board support, official images, custom Android and Linux on the existing board |
| `docs/controller.md` | Replacement controller, documented interfaces and feasibility gaps |

Only the Android thread may run the existing offline VM during research.
Use one VM at a time on the 8 GB Mac. Keep raw artifacts local. No device
changes, vendor contact, APK execution or flashing during research.

For each design report the evidence, assumptions, minimum prototype,
blocking dependencies, reversibility and the next decisive test. Compare
local playback, HDMI input, focus, keystone and cooling separately.
Mark each as observed, documented for this board, inferred or unknown.
For the final ranking first check standalone use and safe cooling. Then
compare control of boot, OS updates, privileges, background services,
radios and hardware. Report confidence separately. A theoretical design
with missing drivers is not a verified replacement.
