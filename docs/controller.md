# Replacement controller with X3 optics

Keep the original board for the [offline milestone](plan.md). Neither
candidate below has a verified X3 panel configuration. Both need a local
player and a separate way to protect the optical assembly if cooling fails.
Confidence in a working replacement is low. No hardware tests were run.

## What the X3 evidence establishes

The [device photos](x3.md#enclosure-and-board-observations) show
`EMB-HI352X3-V01A-1241`, a connector marked `LVDS 720P`, a separate
`SP` / `WJ-007` power board and a soldered radio module. The connector
label suggests LVDS. It gives no panel part number, native resolution,
pinout or HDMI mode. I found no public schematic or replacement listing
that ties this board revision to a specific panel.

The [installed apps](apks.md#hardware-and-setup) contain HDMI input,
autofocus and keystone names. They do not identify the motor driver or
the controller responsible for cooling. The absence of a fancontrol string
leaves both hardware and software control possible. The [V1.158 package](firmware.md)
yielded no usable board configuration. Its target remains uncertain.

## First prototype using the stock HDMI input

Test the Linux player outside the closed projector first. This tests the
same video path as an internal player without changing the cooling system.
It still needs an external computer during this test. Moving it inside
would give the owner control of playback only. Stock Android still boots
with its own privileges, services, updates and radios. Keep the stock
remote for source selection, focus and geometry. No X3 evidence establishes
HDMI-CEC control, automatic HDMI selection or an internal HDMI header.

### Before buying parts

Use an existing HDMI source and cable with the closed X3 offline. Show a
local grid with labeled corners and fine text, then a clip with sound.
Leave source-side geometry correction off. Record the video mode and
compare sharpness and geometry with the same grid on stock USB playback.

1. Start the source first, then cold-start the X3. Select HDMI with the
   stock remote. Check audio, all four corners, manual focus and autofocus.
   Apply an obvious keystone adjustment and check the grid itself.
2. Return to Home, play from USB and return to HDMI by remote. Record
   whether focus and correction persist or can be restored offline.
3. Shut down normally and let cooling finish. Cold-start the X3 with the
   source off. Start the source after Home appears. Repeat with the source
   already playing. Record automatic return, required key presses and
   whether video and sound recover after source sleep and wake.

Drop the stock HDMI path if a known-good source and cable at a supported
mode cannot restore stable video and sound offline, or if focus or required
geometry cannot be recovered by remote. Stop on abnormal cooling. Manual
HDMI selection passes the remote-only goal but rules out unattended startup.
If removing stock Android is mandatory, skip this design. A pass here says
nothing about CM4 USB compatibility or internal thermal margins.

### Parts for one player

| Item | Purpose | EUR |
|---|---|---:|
| [CM4002016 at Welectron](https://www.welectron.com/Raspberry-Pi-Compute-Module-CM4002016-16-GB-2-GB-RAM) | 2 GB RAM, 16 GB eMMC, no Wi-Fi or Bluetooth | 89.90 |
| [Waveshare CM4-NANO-B at BerryBase](https://www.berrybase.de/nano-base-board-b-fuer-raspberry-pi-compute-module-4) | Carrier with mini HDMI and USB host | 24.90 |
| External regulated 5 V USB-C supply rated for 3 A | Independent player power | 10–15 |
| Mini HDMI to HDMI cable | Stock input | 5–10 |
| USB 2.0 hub and USB infrared remote with HID receiver | Remote and existing media stick on one host port | 20–35 |
| Insulating bench case with clearance for cooling | Protect the player | 10–20 |

The first two prices are retail references. The rest are allowances.
Budget EUR 159.80–194.80 before shipping, assuming an existing media stick,
setup computer and USB data cable. An optional two-input HDMI switch and
extra cable add an estimated EUR 20–40 if the socket must stay available.
This excludes custom mounting and all replacement optics electronics.
Without a panel match, a price for a complete controller swap would be speculative.

For the [Waveshare CM4-NANO-B, SKU 21726](https://www.waveshare.com/cm4-nano-b.htm),
the switch in OFF routes USB to the single Type-A port and allows eMMC
boot. ON routes USB data to Type-C for programming. The microSD socket is
for Lite modules only. With OFF and Linux in host mode, eMMC playback
software can use a media stick and HID receiver together through the hub.
This follows from the port routing. Waveshare does not certify this device
combination. Without the hub there is only one socket for two peripherals.
Verify both devices appear in `lsusb -t` after cold boot. Play from the
stick while seeking and pausing by remote. Reject this hub and peripheral
combination if either device resets, disappears or misses repeated commands.
Prepare Linux and Kodi on eMMC, enable USB host mode and start Kodi locally
without network services. Use a separate IR receiver in sight of the remote.
Test for conflicting X3 key codes. No setup computer should be needed
after provisioning.

### Power and space

The [CM4 datasheet, sections 5.2 and 5.3](https://pip-assets.raspberrypi.com/categories/634-raspberry-pi-compute-module-4/documents/RP-008168-DS-4-cm4-datasheet.pdf)
gives typical currents of 0.4 A idle and 1.4 A operating. At 5 V that is
2 W and 7 W for the module. A 15 W supply leaves 8 W at typical load for
the carrier, USB devices and peaks. This is a planning allowance. Check
the carrier and hub current limits separately. Measure peak draw at boot,
during USB access and during sustained decoding on the external supply.
Check for undervoltage and throttling. Shut Linux down before removing power.
The projector remote does not establish a shutdown sequence for the player.

The carrier measures 56 × 41 mm in plan. Check actual stack
height with cooling, cable bends, mounting clearance, IR visibility and
access for removable media. The [photos](x3.md) show wires along the seam
and a ribbon behind the trim. Neither area is confirmed free. An internal
player would still need a route to the external HDMI socket and independent
low-voltage power. No spare X3 current rating or thermal margin is documented.
Do not assume the X3 USB port can supply the player. Keep it outside unless
fit, unobstructed airflow, component temperature limits and safe shutdown
can all be verified. Include the case where the X3 fan stops while Linux runs.

### Acceptance tests on the assembled X3

| Function | Status for stock HDMI with Linux | Decisive check |
|---|---|---|
| Local playback | Inferred | Cold boot offline, browse USB by remote, play H.264 with stereo audio, seek and shut down. |
| HDMI input | Inferred from app identifiers | Record advertised modes, select a supported mode and repeat with each device starting first. Check audio and source retention after power cycling. |
| Focus | Unknown on HDMI | Compare manual and automatic focus on the same fine grid from USB and HDMI. |
| Keystone | Unknown on HDMI | Disable player transforms. Apply a visible manual correction on HDMI and check all four grid corners. Repeat with automatic correction, after switching sources and after reboot. |
| Cooling | Original hardware retained, behavior unknown | Compare fan startup, sustained playback and shutdown with the stock baseline. Stop on abnormal cooling. This test cannot qualify an internal heat load. |

If only the Android menus change shape, record HDMI correction as failed.
If the X3 cannot correct HDMI, a Linux transform could cover local files
only. An external HDMI source would bypass it. None of these tests has run.

## Two video paths for replacing the mainboard

1. **Digital View LS-1920-HDMI.** The [manufacturer](https://www.digitalview.com/controller-ls-1920-hdmi)
   lists one HDMI input, a scaler, selectable panel timings, single or dual
   LVDS, IR control and audio line output. Prefer this path if the exact
   panel has a supported timing and cable. Confirm the board revision and
   availability in single quantities. The vendor lists minimum orders.
2. **TI HDMI/DVI to LVDS bridge.** [SLLA325A](https://e2e.ti.com/cfs-file/__key/communityserver-discussions-components-files/138/slla325a.pdf)
   describes a DVI receiver and LVDS serializer such as the TFP401A and
   SN75LVDS83B. This is a reference design. The player must supply panel
   timing directly. The receiver requires DVI-compatible video without
   HDMI audio packets. Use this path only for a fixed source unless a
   separate input processor handles scaling and audio.

For either path, match the panel datasheet against the controller's
connector pinout, supply and power sequence, active pixels, pixel clock,
blanking, sync polarity, channel count, bit depth and bit mapping.
[TI's mapping guide](https://www.ti.com/lit/an/snla014/snla014.pdf)
shows why JEIDA and VESA can assign different bits to the same lanes.
Check image orientation through the optics as well.

## Standalone concept with a replacement controller

Use an internal [Compute Module 4](https://pip-assets.raspberrypi.com/categories/634-raspberry-pi-compute-module-4/documents/RP-008169-DS-8-cm4-product-brief.pdf)
without wireless, with eMMC and a carrier for USB media, HDMI output and
a compatible remote receiver. Run a local Linux player. A two-input HDMI
switch ahead of the scaler would select the player or the external socket.
The remote must still select sources when the player is off screen.
Allow space, power and airflow for the carrier, scaler and audio amplifier.
Fit and compatibility with the original remote and speakers are unknown.

| Function | Replacement status | What would establish it |
|---|---|---|
| Local playback | Inferred | Cold boot without a network or account, browse USB by remote and play a file with sound. |
| HDMI input | Inferred for the scaler, unknown for the bridge with arbitrary sources | Switch both ways and check supported modes, audio and reconnect behavior. Test protected sources separately if required. |
| Focus | Unknown | Identify the actuator, driver, current limits, travel limits and position feedback. Verify manual adjustment first. Autofocus also needs a focus or distance signal and calibration. |
| Keystone | Inferred for local playback, unknown for HDMI | Check a grid at the intended angles. A player-side transform misses external video. Both sources need correction after selection if they share one transform. |
| Cooling | Unknown | Establish sensor locations, limits, fan feedback, fault response and any required cooldown before considering illumination. |

These ratings apply to the proposed system. No row has been observed or
documented for a replacement on this X3 board revision.

## Focus and sensor identification

No public part number found for this X3 revision ties the lens to a motor,
camera, range sensor or tilt sensor. A focus command in an APK cannot
distinguish them. Look for an assembly drawing or module markings that
identify the motor and driver together. A DC motor needs direction and
travel control. A stepper needs phase order, rated current and a position
reference. Neither type is established here.

The [ST VL53L1 datasheet](https://www.st.com/resource/en/datasheet/vl53l1.pdf)
documents multizone distance measurement and projector keystone support.
This is an example of a possible sensor, with no evidence of an X3 match.
A distance-based design needs a calibrated distance-to-lens-position
table. Automatic geometry also needs the screen plane relative to the lens.
A single center distance cannot supply that plane. Retaining the stock
optical controls avoids having to reproduce these calibrations.

## Light and cooling

Identify the emitter and its driver separately. Establish which board owns
current regulation, enable, dimming and thermal shutdown. For an LED source,
require documented current and voltage limits and driver fault behavior.
A scaler's backlight PWM output provides no evidence of a compatible power
stage. [TI's projector driver](https://www.ti.com/lit/ds/symlink/dlpa4000.pdf)
illustrates the distinction between illumination current and control.
[TI's optical module guide](https://www.ti.com/lit/an/dlpa078c/dlpa078c.pdf)
covers focus and thermal limits. Both describe DLP examples. Neither
identifies X3 parts or supplies X3 limits.

Require an independent interlock that keeps the light off until cooling
is confirmed and shuts it off on fan failure, invalid sensor readings,
overtemperature or loss of control. Preserve the air path and any required
fan run-on. A tachometer can detect a stall, as in the
[Microchip EMC2301](https://ww1.microchip.com/downloads/aemDocuments/documents/MSLD/ProductDocuments/DataSheets/EMC2301-2-3-5-Data-Sheet-DS20006532A.pdf).
It cannot prove airflow through the optics. The X3 fan interface is unknown.
If protection depends on the original board and cannot be independently
verified, stop. The power board and mains circuitry stay untouched.

## Decision and minimum prototype

The next decisive check is to find an exact panel part number and revision
in existing records or a public parts list, then compare its datasheet
with the controller timing table and cable drawing. With only the connector
marking, defer purchase. A panel match would clear only the video question.

The smallest independent prototype uses the player, remote, switch, scaler
and a documented matching spare panel on a low-voltage bench. Check both
sources with a grid and color bars. Simulate fan, temperature and controller
faults with an indicator in place of the light. Verify that every fault
removes permission to illuminate even if Linux hangs. This cannot validate
actual temperatures or safe operation inside the X3.

The bench test leaves the projector intact. A later swap would be reversible
only with removable adapters, unchanged mounts and the original board,
cables and cooling parts retained. No such fit has been established.

The owner could choose Linux startup, OS updates, administrator access and
background services, and omit radios. Module boot firmware and scaler
firmware remain separate dependencies. Control of focus, illumination and
cooling depends on the missing interface documentation. Until standalone
playback and safe cooling both pass, exclude this design from the ranking
of working systems.
