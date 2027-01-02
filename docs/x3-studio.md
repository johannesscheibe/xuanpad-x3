# X3 Plus 0.7 device test

The second BeamerCheck 1.5 run showed picture mode changing from 3 to 1.
Sharpness went from 50 to 75, saturation from 50 to 60 and color
temperature from 0 to 1. All four values returned to baseline in C.
Android media volume went from 47 to 30. In the first Studio test the
owner saw the new values in the projector settings and confirmed a
visible change in video content. The Android test pattern appeared unchanged.
The test did not establish which individual setters work on each input.

## USB video test

The owner verified USB playback and the picture editor during playback
in preview 2. Saturation visibly changed the video. The effect of the
other picture controls remains unconfirmed.

Preview 2 opens the USB browser. Finish any pending changes in preview 1
before uninstalling it. Local development builds use temporary signatures.
Removing the preview deletes its local profiles. Leave X3 Plus installed.

1. Allow read access. Select the USB drive if needed. Open `X3-Test.mp4`.
2. Check sound, OK to pause and resume, and left/right to seek ten seconds.
3. During playback press Up. The same video should continue in the editor.
   Change saturation, check the video, then press Back. Confirm the original
   color returns and the film fills the screen again.
4. Press Back to return to the file list. Check an empty folder, a removed
   stick and **Neu einlesen** after reconnecting it.

In the integrated build, holding OK on USB opens the original file manager
for APKs and other files. The HDMI tile still opens the vendor selector.
**Diagnose → HDMI und Quellen** shows the source manager readings taken
when opening diagnostics. The IDs and signal codes have no verified port
mapping. Readings after leaving HDMI may describe the launcher input.

## Picture controls

Build the standalone preview with `bash tools/build.sh studio`. Install
`build/studio/X3-Studio.apk` alongside X3 Plus. The preview uses the same
editor as **Bild + Ton** in Plus. The two apps store profiles separately.
Both change the same device settings. Finish or revert a preview before
switching apps. Leave the startup picker on X3 Plus.

1. Disconnect Wi-Fi. Record the original mode, sharpness and volume.
2. Move **Schärfe** one step. Check the value and the line pattern.
   Choose **Zurücksetzen**. Verify the starting value in the original menu.
   Stop if the projector fails to restore it.
3. Switch between modes 3 and 1. Check the other rows. Press Back, reopen
   and verify all six picture values. The trial ranges are 0 to 100 for
   scalar picture settings and 0 or 1 for color temperature.
4. Lower volume one step. Save a picture profile, restore, then load it.
   Confirm volume stays unchanged when loading the picture profile.
5. Test **Behalten** and reopen. Check what survives a cold start.
   Restore the recorded values manually after this test.

Preview writes take effect immediately. Back requests restoration. Home,
power loss or a crash can leave changed settings active. Reopen the same
app and choose **Zurücksetzen** before uninstalling it. Only the six
picture values and media volume are checked. Manufacturer presets may
affect other settings. Keep the original menu available.

## 1.0 offline acceptance

Follow the [RC test and recovery steps](offline.md#abnahme-für-x3-plus-10)
on the original projector with the remote, no network, no account and no
connected computer. Keep [thermal protection](android.md#cooling) enabled.

- [ ] Cold boot, Home and recovery after a power cycle work without visiting the vendor launcher.
- [ ] Browse USB media, play, pause, seek and return to X3.
- [ ] Switch HDMI sources and recover after disconnecting a source.
- [ ] Control picture, sound, focus and geometry directly from X3.
- [ ] Save and restore profiles and recover from a failed adjustment.
- [ ] Export diagnostics to USB and check the file on the stick.
- [ ] With the release package, install a signed USB update and check that settings survive. The preview has no installer.
- [ ] Verify normal cooling, warnings and shutdown. Document the offline recovery procedure.

Track firmware and boot ownership separately in the [system plan](plan.md).
