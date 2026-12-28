# A local home screen on stock X3 Android

Keep the stock launcher installed and enabled. Try a local media menu as
an ordinary app first. Promote it to Home only if the remote can still
reach projector controls and restore the original Home offline. The
[standalone baseline](plan.md#first-milestone) and cooling checks remain
open. This design cannot yet qualify as a standalone replacement.

## Evidence from the installed build

On 2026-12-28, `bash tools/vm-inspect.sh apks` returned `verified 97 87`
and `X3-PASS`. The offline guest checked hashes and manifest package
names for the [December export](apks.md). No APK ran. No device settings
changed. The results apply to the [Android 9 unit](x3.md), with no
evidence that [V1.158](firmware.md) contains the same apps.

The [scanner](../tools/inspect_apks.py) searches DEX bytes for eight
literal package names. In the table, short names start with `com.smart.`
unless shown in full. Each row lists names found in the source package.

| Source | DEX matches | Other evidence |
|---|---|---|
| `com.launcher` | ai.graphics | Declares android.uid.system and requests INTERNET and DELETE_PACKAGES |
| setting | ai.graphics, dmg, mware | KeystoneManager, ManualKeystoneActivity and a declared LauncherTaskService |
| dmg | ai.graphics, mware, setting | HDMIIn1Check, HDMIIn2Check and autofocus |
| mware | dmg, setting | Declares USBService, ShortcuWindowService and BootLogoService |
| adevice | mware | Declares AdService and BootReceiver |

Keep setting, dmg and mware together. Each names both others. Keep
ai.graphics too. It declares MainReceiver for boot and GraphicsMessengerService
and contains autofocus and keystone strings. A normal app cannot assume
that it inherits the stock launcher's system identity or can call these
services. The scan reports neither callable interfaces nor actual calls.

The target list omits `com.launcher` and all HiSilicon packages. It cannot
show who names the launcher or whether Home starts a required component.
LauncherTaskService gives a reason to check Home after reboot. Its name
does not establish that it selects Home. Keep the setup wizards and TV
components enabled. `com.hisilicon.tvsetting` declares a boot receiver and
requests WRITE_SECURE_SETTINGS. The roles of `com.hisilicon.tv.service`,
`com.hisilicon.tvui` and `com.hisilicon.rmservice` remain unverified.

No other package matched the dotted names of adevice, remote.control,
`com.define.shellservice` or `com.google.android.core.services`. Implicit
intents and native calls can escape this check. Keep package trials
[separate from Home testing](apks.md#package-references-and-test-order).
The MQTT service in remote.control tells us nothing about whether the
handheld remote works without it.

## Public entry points on Android 9

Run `bash tools/vm-inspect.sh apks`. Under each package, an `entry` row
lists the activity, alias target, application and component enabled flags,
export status, permission and fields from one intent filter. A dash means
absent. The following activities are enabled in the manifest and have no
declared application or activity permission. On this Android version,
[activities with filters](https://developer.android.com/guide/topics/manifest/activity-element#exported)
default to exported. Only the video entry below explicitly sets it to true.
Package state, checks inside the activity and actual behavior remain unknown.

| Task | Package / activity | Filter to resolve within that package |
|---|---|---|
| Projector menu | `com.smart.setting/.Sys_Main` | MAIN + LAUNCHER |
| USB browser | `com.hisilicon.explorer/.activity.MainExplorerActivity` | MAIN + LEANBACK_LAUNCHER or MAIN + LAUNCHER |
| Play video | `com.hisilicon.android.videoplayer/.activity.TransitActivity` | VIEW + DEFAULT, content URI, video/* |
| Play audio | `com.hisilicon.android.music/.TransitActivity` | VIEW + DEFAULT, content URI, audio/* |
| Android settings | `com.android.tv.settings/.MainSettings` | android.settings.SETTINGS + DEFAULT |
| Possible source menu | `com.smart.mware/.dialog.SignActivity` | project.action.source + DEFAULT |

For Sys_Main and MainExplorerActivity the guest reported `true true implicit -`.
Both are activities, with the application and activity enabled, a launcher
filter, no explicit export restriction and no required launch permission.
The shared system UID of the target does not itself require the caller to
share it. These are candidates for an ordinary app launch after unlock.
Neither manifest establishes that the menu works offline.

Use the [normal launcher entry](https://developer.android.com/reference/android/content/pm/PackageManager#getLaunchIntentForPackage(java.lang.String))
for Sys_Main and the browser. MAIN filters here lack DEFAULT, so a plain
implicit start can miss them. For playback, grant temporary read access
to a specific local content URI and supply its concrete MIME type.
The video player's separate VideoActivity declares
`com.hisilicon.android.videoplayer.PLAY_PERMISSION`. Use TransitActivity.
The source action is vendor-specific. Its filter gives no documented
extras or guarantee of an HDMI selector. Prefer the stock source key.

**Home recovery is unproven.** The stock com.launcher.MainActivity
declares MAIN, HOME and DEFAULT. In com.android.tv.settings both
android.settings.HOME_SETTINGS and MANAGE_DEFAULT_APPS_SETTINGS lead to
EmptyStubActivity. A successful lookup alone cannot establish that the
owner can change Home. Do not rely on that route for rollback.

## Hardware evidence

The scanner reads the [DEX method_ids table](https://source.android.com/docs/core/runtime/dex-format)
in each selected DEX. It records class and method names, including
references to external code. For the two fan method names the scanner also decodes class definitions
and walks [DEX instructions](https://source.android.com/docs/core/runtime/dalvik-bytecode)
at instruction boundaries, skipping data payloads. It matches ordinary
invoke and invoke-range targets by method index within each DEX.

### Cooling

All three packages define getFanSpeed and setFanSpeed on both
com.hisilicon.android.tvapi.CusEx and com.hisilicon.android.tvapi.impl.CusExImpl.
The earlier literal fancontrol search missed these names.

| Package | Method bodies in DEX files containing the names | Direct reads | Direct writes |
|---|---:|---:|---:|
| com.smart.dmg | 5,290 | 3 | 0 |
| com.smart.mware | 11,078 | 0 | 0 |
| com.smart.setting | 21,549 | 0 | 0 |

All three call sites target CusEx.getFanSpeed. The callers under
`com.smart.dmg.autotest.check` are `FanPWMCheck.refrash`,
`FanspeedCheck.check` and `FanspeedCheck.refrash` (DEX spelling).
These are app-level self-test reads. The other two packages show only
API definitions for these names. The counts measure static call sites,
not how often the code runs.

The scan cannot exclude reflection, native calls or other control paths.
It establishes neither a cooling controller nor an independent thermal
shutdown. Keep all three packages enabled. Do not test fan writes or
suspend services. There is no evidence here that a local home screen
needs to manage cooling.

### Projection and input

- **Focus.** setting's hi.setting.Api includes getAutofocusEnable and
  getBootAutofocusEnable with matching setters. dmg's util.Api also
  includes the autofocus pair. These names suggest policy switches.
  They do not identify a motor driver or a command to focus on demand.
- **Keystone.** setting contains ManualKeystoneActivity.setKeyStone,
  ManualKeystoneActivity1.adjustTrapezoidLevel and
  util.KeyStoneManager.resetKeyStone. Its hi.setting.Api also names
  getAutoTrapezoidEnable. Use the main menu for manual and automatic
  adjustment. Method names are no public Android contract.
- **HDMI.** dmg contains util.ShortcutKey.handleKeycodeHdmiIn and
  util.DisplayMangerStaticValues.setHDMI_IN alongside the two test
  classes. This supports testing the remote first. Neither input count
  nor a public port selection API follows from these identifiers.

## Libraries outside the apps

The extended scan covers 20 packages matching com.hisilicon.*, com.smart.*,
com.launcher or com.android.tv.settings. None contains a lib/ entry ending
in .so. No complete DEX string matched the scanner's libNAME.so pattern.
System.loadLibrary appears in dmg, mware and setting. The loaded names
and native implementations remain unknown. Code can pass a short name
or load a library from the system image.

Under com.hisilicon, bootwizard, tv.service, tvsetting and tvui declare
com.hisilicon.android, com.hisilicon.dtv and com.hisilicon.android.tvapi.
rmservice lists the first two. These manifest dependencies identify
shared libraries, without establishing whether each is mandatory or
contains native code. Copying APKs alone would leave those dependencies
unaccounted for.

## Minimum test without a new launcher

After approval, use the assembled unit offline. Leave Home unchanged.
Start the stock explorer from the app list, select a known USB clip,
play it and return. Open the projector menu, check each existing focus
and keystone mode, then switch to a live HDMI source and back. Record
which activities the user can actually reach. This verifies the user
route only.

If an ordinary intent tester is already available, resolve the table
entries from its own app identity and compare the returned components.
Launch only the normal menus and local media with the remote available.
Record missing handlers, permission denials, blank screens and successful
returns separately. Do not change defaults to perform this test.

On 2026-12-28, [X3 Home 0.1](home.md) opened both the USB file manager
and projector settings on the X3. This confirms third-party access to
those two menus. Back returned from both menus to X3 Home. Home opened
the stock launcher. X3 Home remained available after reboot. USB video played smoothly with audio.
Pause, seeking and returning to X3 Home worked.

## Optional prototype and rollback

Use one ordinary Android 9 activity with directional navigation and visible
focus. OK opens an entry and Back returns to the selected item. Keep the
menu usable when an entry is missing or denied. Request no network access
and add no boot receiver or background service. Only after verifying an
independent recovery route, test a separate MAIN, HOME, DEFAULT filter.
Keep power, fan, motor and geometry control in the stock software.


| Function on the local Home | Evidence level | Pass condition against stock offline baseline |
|---|---|---|
| Local playback | Inferred from browser and player packages | Open USB clip, play, seek, exit and reopen after cold boot |
| HDMI input | Inferred from dmg identifiers | Select active input, see picture, hear audio and return with remote |
| Focus | Inferred from graphics and settings strings | Repeat each working stock focus mode and check sharpness |
| Keystone | Inferred from manual adjustment classes | Adjust a test grid, restore the original values and check after reboot |
| Cooling | Unknown controller. Three self-test reads in dmg | Compare fan startup, sustained playback and shutdown under matched conditions. Stop on abnormal cooling |

These are proposed tests. Matching fan behavior cannot establish thermal
safety or identify the controller. An untested function stays unknown.

Test Home selection separately on the assembled unit.
After the stock baseline passes, verify that normal local installation,
uninstallation and default selection are available. Test the menu as an
app offline. Try Home once if the chooser permits it. Then select it as
default, press Home from playback and repeat after a cold boot without
network, account or computer. Repeat the table with the remote. Record
any setup prompts, ads or return to stock Home. Restore stock Home in
settings, verify Home and cold boot, then uninstall the prototype.
Skip the default change if recovery depends on the new app.

## Owner control

Confidence is high in the inventory and low in persistent Home selection
and offline hardware access. Compared with stock restrictions, the gain
is control over the first menu and which apps the owner opens.

| Area | Control with a local Home |
|---|---|
| Boot | Android may select the activity after startup. Bootloader, setup and boot logo remain under stock control. |
| OS updates | Stock OTA and USB update paths remain. The app.upgrade boot receiver also remains installed. |
| Privileges | Ordinary app permissions only. Existing shared system identities remain. |
| Background services | Home selection leaves boot receivers, overlays and network clients enabled as before. Ads and traffic may persist. |
| Radios | Stock settings still govern Wi-Fi and Bluetooth. Keep the network block and check remote pairing separately. |
| Hardware | The owner chooses entry points. Vendor software retains input switching, projection and cooling. |
