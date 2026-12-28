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

## Minimum prototype

Build one Android 9 activity with a directional pad menu, visible focus,
OK to open and Back to return. Restore focus to the selected item on
return. Use a normal app identity, no INTERNET permission, no boot
receiver and no background service. Include a regular app entry and a
separate [Home intent filter](https://developer.android.com/reference/android/content/Intent#CATEGORY_HOME)
with MAIN, HOME and DEFAULT. Leave the existing default in place initially.

- **USB media** opens the stock file browser. Check
  `com.hisilicon.explorer` for a public TV or regular app entry through
  [PackageManager](https://developer.android.com/reference/android/content/pm/PackageManager#getLeanbackLaunchIntentForPackage(java.lang.String)).
  Let the browser open the file in the installed player. The export
  includes `com.hisilicon.android.videoplayer`, `com.hisilicon.android.music`
  and `com.hisilicon.higallery`. Test with a known playable USB clip.
- **Projector settings** opens the public entry of `com.smart.setting`
  if available. Use the vendor menus for focus and keystone. Check the
  remote shortcut independently while playing video.
- **HDMI** uses the remote's source menu if available. Add a direct tile
  only after confirming a public source picker. Test a live signal and
  the return to Android. The two check names do not establish port count.
- **System settings** opens Android settings for Home selection and
  recovery. Verify a route independent of the prototype before changing
  defaults. If a target is missing or refuses launch, stay in the menu
  and show the tested remote route. Omit unavailable shortcuts.

No public entry above has been confirmed on this build. If only the
original Home can reach an essential control, keep it as default and
use the prototype as a media app. Leave motor commands, geometry writes,
power sequencing and fan control to the installed system.

## Acceptance and rollback

| Function on the local Home | Evidence level | Pass condition against stock offline baseline |
|---|---|---|
| Local playback | Inferred from browser and player packages | Open USB clip, play, seek, exit and reopen after cold boot |
| HDMI input | Inferred from dmg identifiers | Select active input, see picture, hear audio and return with remote |
| Focus | Inferred from graphics and settings strings | Repeat each working stock focus mode and check sharpness |
| Keystone | Inferred from manual adjustment classes | Adjust a test grid, restore the original values and check after reboot |
| Cooling | Unknown. No fancontrol match | Compare fan startup, sustained playback and shutdown under matched conditions. Stop on abnormal cooling |

These are proposed tests. Matching fan behavior cannot establish thermal
safety or identify the controller. An untested function stays unknown.

The decisive test is a reversible Home selection on the assembled unit.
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
