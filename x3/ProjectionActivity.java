package de.lokal.plus;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ProjectionActivity extends Activity {
    private boolean grid;
    private TextView message;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private Map<String,String> before;
    private static final String HELP = "↑ ↓ Schärfe ändern   ·   OK Hinweise   ·   Zurück beenden";
    private final FocusKeys keys = new FocusKeys(this::sendFocus);
    private final Runnable stop = keys::cancel;
    private volatile boolean active;
    private FocusProbe probe;

    @Override protected void onResume() {
        super.onResume();
        active = true;
        if (!grid) return;
        worker.execute(() -> {
            Map<String,String> corners = new LinkedHashMap<>();
            for (String prefix : new String[]{"persist.sys.keystone.", "persist.hisi.keystone."}) {
                for (String corner : new String[]{"lt", "rt", "lb", "rb"}) {
                    String key = prefix + corner;
                    String value = Diagnostics.property(key);
                    if (value.matches("[-+0-9., /:]{1,48}")) corners.put(key, value);
                }
            }
            runOnUiThread(() -> {
                if (!active || isDestroyed()) return;
                String label = "OK öffnet das Trapezmenü des Herstellers";
                if (before != null) {
                    if (corners.isEmpty() || !before.keySet().equals(corners.keySet()))
                        label += "\nEckwerte nicht vergleichbar";
                    else label += before.equals(corners) ? "\nEckwerte unverändert" : "\nEckwerte geändert";
                }
                before = corners;
                message.setText(label);
            });
        });
    }

    @Override protected void onPause() {
        active = false;
        stopFocus();
        super.onPause();
    }

    @Override protected void onDestroy() {
        worker.shutdown();
        super.onDestroy();
    }

    static Intent keystone() {
        return new Intent("project.setting.action.MANUAL_CORRECTION")
                .setClassName("com.smart.setting", "com.smart.setting.ManualKeystoneActivity");
    }

    @Override public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (!focused) stopFocus();
    }

    private void stopFocus() {
        if (message != null) message.removeCallbacks(stop);
        keys.cancel();
    }

    private void sendFocus(boolean up, int command) {
        if (command == -1) message.postDelayed(stop, 1200);
        if (command == 0) message.removeCallbacks(stop);
        worker.execute(() -> {
            if (!active && command != 0) return;
            try {
                if (probe == null) probe = FocusProbe.connect();
                if (probe.move(up, command) == 0) return;
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                android.util.Log.w("X3-Fokus", e.getClass().getSimpleName());
            }
            runOnUiThread(() -> {
                if (!active || isDestroyed()) return;
                stopFocus();
                message.setVisibility(View.VISIBLE);
                message.setText("Fokusbefehl fehlgeschlagen   ·   Zurück beenden");
            });
        });
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        grid = getIntent().getBooleanExtra("grid", false);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        FrameLayout root = new FrameLayout(this);
        root.addView(new Pattern());
        message = new TextView(this);
        message.setTextColor(Color.WHITE);
        message.setTextSize(20);
        message.setGravity(Gravity.CENTER);
        message.setBackgroundColor(0xff102f49);
        message.setPadding(24, 12, 24, 12);
        message.setText(grid ? "OK öffnet das Trapezmenü des Herstellers   ·   Zurück zum Raster"
                : HELP);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(-2, -2,
                grid ? Gravity.CENTER : Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        if (!grid) params.bottomMargin = getResources().getDisplayMetrics().heightPixels / 24;
        root.addView(message, params);
        setContentView(root);
    }

    @Override public boolean onKeyDown(int key, KeyEvent event) {
        if (!grid && (key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_DOWN)) {
            if (active && hasWindowFocus()) keys.down(key == KeyEvent.KEYCODE_DPAD_UP, event.getRepeatCount() > 0);
            return true;
        }
        if (key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER) {
            if (event.getRepeatCount() > 0) return true;
            if (!grid) {
                stopFocus();
                message.setText(HELP);
                message.setVisibility(message.getVisibility() == View.VISIBLE ? View.INVISIBLE : View.VISIBLE);
                return true;
            }
            try {
                startActivity(keystone());
            } catch (ActivityNotFoundException | SecurityException e) {
                message.setText("Trapezmenü nicht verfügbar.");
            }
            return true;
        }
        return super.onKeyDown(key, event);
    }

    @Override public boolean onKeyUp(int key, KeyEvent event) {
        if (!grid && (key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_DOWN)) {
            keys.up(key == KeyEvent.KEYCODE_DPAD_UP, event.isCanceled());
            return true;
        }
        return super.onKeyUp(key, event);
    }

    private final class Pattern extends View {
        private final Paint paint = new Paint();

        Pattern() {
            super(ProjectionActivity.this);
            paint.setTextAlign(Paint.Align.CENTER);
        }

        @Override protected void onDraw(Canvas canvas) {
            int w = getWidth(), h = getHeight();
            if (!grid) {
                canvas.drawColor(Color.BLACK);
                paint.setColor(Color.WHITE);
                paint.setStyle(Paint.Style.FILL);
                int r = Math.min(w / 9, h / 8);
                target(canvas, w / 2, h / 2, r);
                for (int x : new int[]{w / 8, 7 * w / 8})
                    for (int y : new int[]{h / 6, 3 * h / 4})
                        target(canvas, x, y, r * 2 / 3);
                return;
            }
            canvas.drawColor(0xff06182b);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2);
            paint.setColor(0xff658aa5);
            for (int i = 1; i < 16; i++) canvas.drawLine(i*w/16f, 0, i*w/16f, h, paint);
            for (int i = 1; i < 9; i++) canvas.drawLine(0, i*h/9f, w, i*h/9f, paint);
            paint.setColor(Color.WHITE);
            canvas.drawRect(2, 2, w-2, h-2, paint);
            canvas.drawRect(w/32f, h/18f, w-w/32f, h-h/18f, paint);
            canvas.drawCircle(w/2f, h/2f, h/3f, paint);
            canvas.drawLine(0, 0, w, h, paint);
            canvas.drawLine(w, 0, 0, h, paint);
        }

        private void target(Canvas canvas, int x, int y, int r) {
            paint.setAntiAlias(false);
            int side = r * 2 / 3;
            for (int i = 0; i < 3; i++) {
                int start = x - 3 * side / 2 + i * side;
                int stripe = 1 << i;
                int span = side - 6;
                for (int d = 0; d + stripe <= span; d += 2 * stripe) {
                    canvas.drawRect(start + d, y - side, start + d + stripe, y - 6, paint);
                    canvas.drawRect(start, y + d, start + span, y + d + stripe, paint);
                }
            }
            paint.setAntiAlias(true);
            paint.setTextSize(r * 0.34f);
            canvas.drawText("X3   8B   0O   5S", x, y + r, paint);
        }
    }
}
