package de.lokal.plus;

import android.content.Context;
import android.graphics.Color;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.widget.TextView;
import android.widget.Toast;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class HdmiControls extends TextView {
    private static final String[] LABELS = {"Bildmodus", "Schärfe", "Sättigung", "Helligkeit",
            "Kontrast", "Farbtemperatur", "Lautstärke"};
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final StudioSettings settings;
    private final Handler main = new Handler(Looper.getMainLooper());
    private volatile StudioDevice device;
    private StudioControls controls;
    private StudioControls.Preview preview;
    private int index = StudioControls.VOLUME;
    private boolean busy;
    private boolean closing;
    private boolean recovering;
    private volatile boolean released;
    private volatile boolean detached;

    HdmiControls(Context context) {
        super(context);
        settings = new StudioSettings(context.getSharedPreferences("hdmi", Context.MODE_PRIVATE));
        setVisibility(GONE);
        setTextSize(18);
        setTextColor(Color.WHITE);
        setBackgroundColor(0xee081c2c);
        setGravity(Gravity.CENTER);
        setPadding(24, 12, 24, 12);
    }

    void showPending() {
        if (!settings.pending()) return;
        recovering = true;
        setVisibility(VISIBLE);
        setText("Offene HDMI-Vorschau\nOK Behalten    Zurück Verwerfen");
    }

    boolean handle(int key, int repeat) {
        if (released || detached) return true;
        if (getVisibility() != VISIBLE) {
            if (key != KeyEvent.KEYCODE_DPAD_UP && key != KeyEvent.KEYCODE_MENU) return false;
            if (repeat == 0 && !closing) {
                setVisibility(VISIBLE);
                setText("Bild und Ton …");
                change(0);
            }
            return true;
        }
        if (key == KeyEvent.KEYCODE_BACK || key == KeyEvent.KEYCODE_ENTER || key == KeyEvent.KEYCODE_DPAD_CENTER) {
            if (repeat == 0 && !closing) finish(key == KeyEvent.KEYCODE_BACK);
            return true;
        }
        if (recovering) return false;
        if (key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_DOWN) {
            if (!busy && !closing) {
                index = (index + (key == KeyEvent.KEYCODE_DPAD_UP ? -1 : 1) + LABELS.length) % LABELS.length;
                change(0);
            }
            return true;
        }
        if (key != KeyEvent.KEYCODE_DPAD_LEFT && key != KeyEvent.KEYCODE_DPAD_RIGHT) return false;
        if (!busy && !closing && (repeat == 0 || (index != 0 && index != 5)))
            change(key == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 1);
        return true;
    }

    private void connect() {
        if (controls != null) return;
        AudioManager audio = getContext().getSystemService(AudioManager.class);
        device = new StudioDevice(audio);
        controls = new StudioControls(device, audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
        preview = new StudioControls.Preview(controls, settings);
    }

    private void change(int direction) {
        busy = true;
        int field = index;
        worker.execute(() -> {
            if (released) return;
            String result;
            try {
                connect();
                if (detached) return;
                boolean ok = direction == 0 || preview.adjust(field, direction);
                int value = controls.read()[field];
                result = LABELS[field] + "    " + (value < 0 ? "nicht verfügbar" : "‹   " + value + "   ›")
                        + (ok ? "" : "   ·   Änderung unbestätigt");
            } catch (RuntimeException | LinkageError e) {
                result = "Bild und Ton nicht verfügbar";
            }
            String label = result;
            post(() -> {
                if (released || detached) return;
                busy = false;
                setText(label + "\n↑ ↓ Auswahl    ← → Ändern    OK Behalten    Zurück Verwerfen");
            });
        });
    }

    private boolean resolve(boolean discard) {
        try {
            if (!settings.pending()) return true;
            if (!discard) return settings.clear();
            connect();
            return !detached && preview.restore();
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    private void finish(boolean discard) {
        closing = true;
        worker.execute(() -> {
            boolean ok = resolve(discard);
            post(() -> {
                if (released || detached) return;
                closing = false;
                recovering = !ok;
                if (ok) setVisibility(GONE);
                else setText("Änderung unbestätigt. Zurück zum Zurücksetzen oder OK zum Behalten.");
            });
        });
    }

    void surfaceLost() {
        detached = true;
        StudioDevice current = device;
        if (current != null) current.disconnect();
    }

    void release(Runnable closeInput) {
        released = true;
        if (getVisibility() == VISIBLE && !detached) {
            boolean discard = !recovering && !closing;
            worker.execute(() -> {
                boolean ok = !discard || resolve(true);
                main.post(() -> {
                    if (!ok) Toast.makeText(getContext(), "Offene Vorschau. HDMI erneut öffnen.", Toast.LENGTH_LONG).show();
                    closeInput.run();
                });
            });
        } else {
            closeInput.run();
        }
        worker.shutdown();
    }
}
