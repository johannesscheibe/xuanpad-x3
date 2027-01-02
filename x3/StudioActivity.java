package de.lokal.plus;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.os.Bundle;
import android.view.KeyEvent;
import android.widget.FrameLayout;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import static de.lokal.plus.StudioControls.*;

public final class StudioActivity extends Activity {
    private static final String LAST_AUDIBLE = "lastAudible";
    private static final String[] PROFILES = {"Profil 1", "Profil 2", "Profil 3"};
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private StudioView view;
    private SharedPreferences prefs;
    private StudioSettings settings;
    private StudioControls controls;
    private StudioControls.Preview preview;
    private int[] values = UNKNOWN.clone();
    private boolean busy;
    private boolean refresh;
    private boolean pendingExit;
    private int maximum;
    private AlertDialog choice;
    private UsbPlayer player;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getPreferences(MODE_PRIVATE);
        settings = new StudioSettings(prefs);
        String path = getIntent().getStringExtra("video");
        view = new StudioView(this, path != null, this::click, this::adjust);
        if (path == null) setContentView(view);
        else {
            FrameLayout stage = new FrameLayout(this);
            stage.addView(view);
            player = new UsbPlayer(this, path, view);
            stage.addView(player);
            setContentView(stage);
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (player != null) {
            player.resumeVideo();
            if (!player.editing()) return;
        }
        if (busy) refresh = true;
        else load();
    }

    @Override protected void onPause() {
        if (player != null) player.pauseVideo();
        super.onPause();
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        if (player != null && !player.editing()) {
            int key = event.getKeyCode();
            if (key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_MENU) {
                if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
                    player.setEditing(true);
                    load();
                }
                return true;
            }
            if (player.handle(event)) return true;
        }
        return super.dispatchKeyEvent(event);
    }

    private void load() {
        run(() -> {
            AudioManager audio = getSystemService(AudioManager.class);
            maximum = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
            controls = new StudioControls(new StudioDevice(audio), maximum);
            preview = new StudioControls.Preview(controls, settings);
            return settings.pending() ? "Offene Vorschau. Behalten oder zurücksetzen."
                    : !completePicture(controls.read()) ? "Bildwerte unvollständig. Bitte Originalmenü nutzen."
                    : "Pfeile ändern den Wert. Zurück verwirft die Vorschau.";
        });
    }

    private interface Action { String execute(); }

    private void run(Action action) {
        busy = true;
        view.render(values, maximum, true, "Werte werden geprüft …");
        worker.execute(() -> {
            String result;
            try {
                result = action.execute();
            } catch (RuntimeException | LinkageError e) {
                result = "Abfrage fehlgeschlagen. Originalmenü verwenden.";
            }
            int[] current = controls == null ? UNKNOWN.clone() : controls.read();
            String message = result;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                busy = false;
                values = current;
                if (refresh) {
                    refresh = false;
                    load();
                    return;
                }
                view.render(values, maximum, false, message);
                if (pendingExit) {
                    pendingExit = false;
                    onBackPressed();
                }
            });
        });
    }

    private void adjust(int index, int direction) {
        if (busy || controls == null) return;
        run(() -> {
            int[] before = controls.read();
            int target = controls.next(index, before[index], direction);
            if (target < 0) return "Wert nicht verfügbar.";
            if (target == before[index]) return "Grenze erreicht.";
            if (!preview.remember(before, index == VOLUME)) return "Ausgangswerte fehlen. Keine Änderung.";
            return controls.set(index, target) ? "Vorschau aktiv. Zurück verwirft die Änderungen."
                    : "Wert nicht bestätigt. Bitte zurücksetzen.";
        });
    }

    private void click(int index) {
        if (busy) return;
        if (index == VOLUME && controls != null) {
            run(() -> {
                int[] before = controls.read();
                int current = before[VOLUME];
                if (current < 0) return "Lautstärke nicht verfügbar.";
                int target = controls.muteTarget(current, prefs.getInt(LAST_AUDIBLE, 0));
                if (target < 0) return "Mit → die Lautstärke erhöhen.";
                if (current > 0 && !prefs.edit().putInt(LAST_AUDIBLE, current).commit())
                    return "Lautstärke konnte nicht gespeichert werden.";
                if (!preview.remember(before, true)) return "Lautstärke nicht verfügbar.";
                if (!controls.set(VOLUME, target)) return "Lautstärke nicht bestätigt.";
                return current > 0 ? "Ton aus. OK schaltet ihn wieder ein." : "Ton an.";
            });
        } else if (index == 11) {
            if (settings.pending()) {
                view.render(values, maximum, false, "Zuerst behalten oder zurücksetzen.");
                return;
            }
            try {
                startActivity(new Intent("project.setting.action.picture_mode").setPackage("com.smart.setting"));
            } catch (RuntimeException e) {
                view.render(values, maximum, false, "Originalmenü nicht verfügbar.");
            }
        } else if (index == 7) {
            run(() -> settings.clear()
                    ? "Aktuelle Werte übernommen." : "Speichern fehlgeschlagen.");
        } else if (index == 8) {
            restore(false);
        } else if (index == 9 || index == 10) {
            choice = new AlertDialog.Builder(this)
                    .setTitle(index == 9 ? "Bildprofil speichern" : "Bildprofil laden")
                    .setItems(PROFILES, (dialog, slot) -> profile(PROFILES[slot], index == 9))
                    .show();
        }
    }

    private void profile(String key, boolean store) {
        if (store && prefs.contains(key)) {
            choice = new AlertDialog.Builder(this).setTitle(key + " überschreiben?")
                    .setNegativeButton("Abbrechen", null)
                    .setPositiveButton("Überschreiben", (d, i) -> storeProfile(key)).show();
        } else if (store) storeProfile(key);
        else run(() -> {
            int[] target = settings.load(key);
            if (target == null) return key + " ist leer.";
            if (!completePicture(target) || !preview.remember(controls.read(), false)) return "Bildwerte fehlen.";
            return controls.apply(target) ? key + " als Vorschau geladen." : "Profil unvollständig. Bitte zurücksetzen.";
        });
    }

    private void storeProfile(String key) {
        run(() -> {
            int[] picture = controls.read();
            picture[VOLUME] = -1;
            return completePicture(picture) && settings.save(key, picture)
                    ? key + " gespeichert. Lautstärke bleibt separat." : "Bildprofil nicht gespeichert.";
        });
    }

    private void restore(boolean exit) {
        run(() -> {
            if (!settings.pending()) return "Keine offene Vorschau.";
            if (preview == null || !preview.restore()) {
                if (exit) runOnUiThread(this::offerExit);
                return "Rückkehr unbestätigt. Bitte Werte prüfen.";
            }
            if (exit) runOnUiThread(this::leaveEditor);
            return "Ausgangswerte wiederhergestellt.";
        });
    }

    private void offerExit() {
        if (isFinishing() || isDestroyed()) return;
        choice = new AlertDialog.Builder(this).setTitle("Rückkehr nicht bestätigt")
                .setMessage("Beim Schließen bleiben die Ausgangswerte für einen neuen Versuch gespeichert.")
                .setPositiveButton("Schließen", (d, i) -> finish())
                .setNegativeButton("Bleiben", null).show();
    }

    @Override public void onBackPressed() {
        if (player != null && !player.editing()) finish();
        else if (busy) pendingExit = true;
        else if (settings.pending()) restore(true);
        else leaveEditor();
    }

    private void leaveEditor() {
        if (player != null) player.setEditing(false);
        else finish();
    }

    @Override protected void onDestroy() {
        if (choice != null) choice.dismiss();
        if (player != null) player.release();
        worker.shutdown();
        super.onDestroy();
    }
}
