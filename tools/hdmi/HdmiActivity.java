package de.lokal.plus;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Environment;
import android.os.SystemClock;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public final class HdmiActivity extends Activity {
    private final ScheduledExecutorService worker = Executors.newSingleThreadScheduledExecutor();
    private final long start = SystemClock.elapsedRealtime();
    private final ArrayDeque<String> events = new ArrayDeque<>();
    private TextView title, readings, status;
    private String previous = "";
    private long lastChange;
    private volatile long measureUntil;
    private volatile boolean visible;
    private HdmiScreen preview;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(Color.rgb(6,24,43));
        int pad = getResources().getDisplayMetrics().heightPixels / 20;
        page.setPadding(pad,pad,pad,pad);
        title = line(page, 26, 0xff9cebda);
        readings = line(page, 21, Color.WHITE);
        readings.setLines(7);
        line(page, 17, 0xffa9d3ff).setText("HDMI testen · OK hält das Bild, Zurück beendet. Quellenwahl misst bis zu 90 s weiter.");
        LinearLayout actions = new LinearLayout(this);
        page.addView(actions);
        button(actions, "HDMI A", () -> test(false));
        button(actions, "HDMI B", () -> test(true));
        button(actions, "Quellenwahl", () -> open(new Intent("project.action.source")
                .setPackage("com.smart.mware"), "Quellenwahl"));
        button(actions, "X3 Plus", () -> {
            Intent home = getPackageManager().getLaunchIntentForPackage("de.lokal.plus");
            if (home != null) startActivity(home);
            else status.setText("X3 Plus nicht gefunden.");
        });
        button(actions, "USB-Export", this::export);
        status = line(page, 18, 0xffffdb66);
        status.setText("Aktive HDMI-Quelle anschließen. Nach dem Test einmal exportieren.");
        setContentView(page);
        worker.scheduleWithFixedDelay(() -> {
            if (!visible && SystemClock.elapsedRealtime() >= measureUntil) return;
            String value = SourceStatus.read();
            runOnUiThread(() -> {
                if (isDestroyed() || isFinishing()) return;
                if (!value.equals(previous)) {
                    previous = value;
                    lastChange = seconds();
                    event(value);
                }
                title.setText("X3 HDMI    ·    " + seconds() + " s    ·    Letzte Änderung bei " + lastChange + " s");
                readings.setText(value);
            });
        }, 0, 1, TimeUnit.SECONDS);
    }

    private void test(boolean holder) {
        event(holder ? "HDMI B" : "HDMI A");
        preview = new HdmiScreen(this, message -> {
            event(message);
            status.setText(message);
        }, holder);
        preview.show();
    }

    private TextView line(LinearLayout parent, int size, int color) {
        TextView view = new TextView(this);
        view.setTextSize(size);
        view.setTextColor(color);
        parent.addView(view);
        return view;
    }

    private void button(LinearLayout row, String name, Runnable action) {
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setText(name);
        button.setOnClickListener(v -> action.run());
        row.addView(button, new LinearLayout.LayoutParams(0,-2,1));
    }

    private long seconds() {
        return (SystemClock.elapsedRealtime() - start) / 1000;
    }

    private void event(String detail) {
        if (events.size() == 600) events.removeFirst();
        events.addLast(seconds() + " s · " + detail);
    }

    private void open(Intent intent, String name) {
        try {
            startActivity(intent);
            measureUntil = SystemClock.elapsedRealtime() + 90000;
            event(name + " aufgerufen");
            status.setText("Nach der Rückkehr HDMI-Werte prüfen und exportieren.");
        } catch (ActivityNotFoundException | SecurityException e) {
            event(name + " · " + e.getClass().getSimpleName());
            status.setText(name + " nicht verfügbar. Nutze die Quellentaste oder Quellenwahl.");
        }
    }

    @Override protected void onResume() {
        super.onResume();
        visible = true;
        measureUntil = 0;
        event("X3 HDMI sichtbar");
    }

    @Override protected void onPause() {
        if (preview != null && preview.isShowing()) preview.dismiss();
        visible = false;
        event("X3 HDMI verlassen");
        super.onPause();
    }

    private void export() {
        if (previous.isEmpty()) return;
        event("Export\n" + previous);
        String data = "X3 HDMI 0.8-preview3 · Änderungen seit Start\n" + String.join("\n", events) + "\n";
        status.setText("Schreibe Protokoll …");
        worker.execute(() -> {
            try {
                File target = null;
                for (File dir : getExternalFilesDirs(null)) {
                    if (dir == null || !Environment.isExternalStorageRemovable(dir)
                            || !Environment.MEDIA_MOUNTED.equals(Environment.getExternalStorageState(dir))) continue;
                    if (target != null) throw new IOException();
                    target = dir;
                }
                if (target == null) throw new IOException();
                File file = File.createTempFile("X3-HDMI-", ".txt", target);
                byte[] bytes = data.getBytes(StandardCharsets.UTF_8);
                try (FileOutputStream stream = new FileOutputStream(file)) {
                    stream.write(bytes);
                    stream.getFD().sync();
                }
                if (!java.util.Arrays.equals(bytes, Files.readAllBytes(file.toPath()))) throw new IOException();
                runOnUiThread(() -> status.setText("USB · " + bytes.length + " Byte gespeichert\n"
                        + file.getAbsolutePath()));
            } catch (IOException | RuntimeException e) {
                runOnUiThread(() -> status.setText("Export fehlgeschlagen. Genau einen beschreibbaren Stick anschließen."));
            }
        });
    }

    @Override protected void onDestroy() {
        worker.shutdownNow();
        super.onDestroy();
    }
}
