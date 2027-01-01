package de.lokal.plus;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Toast;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class KeystoneActivity extends Activity {
    private static final String[] NAMES = {"Oben links", "Oben rechts", "Unten links", "Unten rechts"};
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private Grid grid;
    private KeystoneDevice device;
    private Keystone original, draft;
    private int corner;
    private boolean paired, busy;
    private String status = "Eckwerte werden gelesen …";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        device = new KeystoneDevice(getSharedPreferences("geometry", MODE_PRIVATE), getPackageManager());
        grid = new Grid();
        setContentView(grid);
        load();
    }

    private void load() {
        busy = true;
        worker.execute(() -> {
            try {
                Keystone values = device.read();
                runOnUiThread(() -> {
                    if (isDestroyed()) return;
                    original = draft = values;
                    busy = false;
                    status = device.recovery() != null ? "OK zum Zurücksetzen des Testwerts" : device.pending() ? "Speichern unterbrochen · OK für Sicherung" : "Vorschau";
                    grid.invalidate();
                });
            } catch (RuntimeException e) {
                runOnUiThread(() -> {
                    if (isDestroyed()) return;
                    busy = false;
                    status = e.getMessage();
                    grid.invalidate();
                });
            }
        });
    }

    private void menu() {
        if (device.recovery() != null) {
            probe(true);
            return;
        }
        if (draft == null) {
            new AlertDialog.Builder(this).setTitle("Trapez").setMessage(status)
                .setPositiveButton("Neu lesen", (d, i) -> load())
                .setNeutralButton("Sicherung prüfen", (d, i) -> restore())
                .setNegativeButton("Zurück", null).show();
            return;
        }
        String[] items = {NAMES[0], NAMES[1], NAMES[2], NAMES[3],
                paired ? "Nur eine Ecke bewegen" : "Gegenüberliegende Ecke spiegeln",
                "Entwurf verwerfen", "Am Projektor speichern", "Sicherung wiederherstellen", "Schreibzugriff testen"};
        new AlertDialog.Builder(this).setTitle("Trapez · " + NAMES[corner])
            .setItems(items, (d, i) -> {
                if (i < 4) corner = i;
                else if (i == 4) paired = !paired;
                else if (i == 5) draft = original;
                else if (i == 6) confirm(draft, false);
                else if (i == 7) restore();
                else probe(false);
                grid.invalidate();
            }).show();
    }

    private void restore() {
        Keystone backup = device.backup();
        if (backup == null) Toast.makeText(this, "Keine Sicherung vorhanden", Toast.LENGTH_LONG).show();
        else confirm(backup, true);
    }

    private void confirm(Keystone target, boolean restoring) {
        if (!restoring && original.encode().equals(target.encode())) {
            Toast.makeText(this, "Keine Änderung", Toast.LENGTH_SHORT).show();
            return;
        }
        StringBuilder text = new StringBuilder("Ändert die Projektion für alle Quellen.\n");
        for (int i = 0; i < 4; i++) text.append("\n").append(NAMES[i]).append("   ").append(target.pair(i));
        new AlertDialog.Builder(this).setTitle(restoring ? "Sicherung anwenden?" : "Trapez dauerhaft speichern?")
            .setMessage(text).setNegativeButton("Abbrechen", null)
            .setPositiveButton("Anwenden", (d, i) -> {
                execute(() -> device.apply(original, target, restoring));
            }).show();
    }

    private void probe(boolean recovery) {
        new AlertDialog.Builder(this)
            .setTitle(recovery ? "Testwert zurücksetzen?" : "Schreibzugriff testen?")
            .setMessage(recovery ? "X3 prüft die gesicherte Ecke und setzt nur den eigenen Testwert zurück."
                : "X3 verschiebt den Wert oben links je Zugriff kurz um einen Pixel und stellt ihn wieder her. "
                + "Kein Bild-Update. Bitte den Projektor eingeschaltet lassen. Der Entwurf wird verworfen.")
            .setNegativeButton("Abbrechen", null)
            .setPositiveButton(recovery ? "Zurücksetzen" : "Testen",
                (d, i) -> execute(() -> KeystoneProbe.run(device))).show();
    }

    private void execute(java.util.function.Supplier<String> operation) {
        busy = true;
        status = "Eckwerte werden geprüft …";
        grid.invalidate();
        worker.execute(() -> {
            String result = operation.get();
            runOnUiThread(() -> {
                if (isDestroyed() || isFinishing()) return;
                new AlertDialog.Builder(this).setTitle("Trapez").setMessage(result)
                    .setPositiveButton("OK", null).show();
                original = draft = null;
                load();
            });
        });
    }

    @Override public boolean onKeyDown(int key, KeyEvent event) {
        if (key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER || key == KeyEvent.KEYCODE_MENU) {
            if (!busy && event.getRepeatCount() == 0) menu();
            return true;
        }
        int dx = key == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : key == KeyEvent.KEYCODE_DPAD_RIGHT ? 1 : 0;
        int dy = key == KeyEvent.KEYCODE_DPAD_UP ? 1 : key == KeyEvent.KEYCODE_DPAD_DOWN ? -1 : 0;
        if (dx == 0 && dy == 0) return super.onKeyDown(key, event);
        if (!busy && draft != null) {
            Keystone next = draft.move(corner, dx, dy, paired);
            status = next == draft ? "Grenze erreicht" : "Vorschau";
            draft = next;
            grid.invalidate();
        }
        return true;
    }

    @Override protected void onDestroy() {
        worker.shutdown();
        super.onDestroy();
    }

    private final class Grid extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        Grid() { super(KeystoneActivity.this); }

        @Override protected void onDraw(Canvas canvas) {
            canvas.drawColor(0xff06182b);
            canvas.scale(getWidth()/1280f, getHeight()/720f);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(25);
            paint.setColor(Color.WHITE);
            if (draft == null) {
                canvas.drawText(status, 640, 345, paint);
                if (!busy) canvas.drawText("OK für Optionen", 640, 390, paint);
                return;
            }
            float[] rect = {0,0,1280,0,0,720,1280,720};
            float[] base = new float[8];
            float[] points = new float[8];
            for (int i = 0; i < 4; i++) {
                base[2*i] = original.x(i);
                base[2*i+1] = 720 - original.y(i);
                points[2*i] = draft.x(i);
                points[2*i+1] = 720 - draft.y(i);
            }
            Matrix transform = new Matrix();
            Matrix compensate = new Matrix();
            if (!compensate.setPolyToPoly(base, 0, rect, 0, 4)) return;
            compensate.mapPoints(points);
            if (!transform.setPolyToPoly(rect, 0, points, 0, 4)) return;
            canvas.save();
            canvas.translate(640, 360);
            canvas.scale(0.86f, 0.86f);
            canvas.translate(-640, -360);
            canvas.concat(transform);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2);
            paint.setColor(0xff588aaa);
            for (int x = 80; x < 1280; x += 80) canvas.drawLine(x,0,x,720,paint);
            for (int y = 80; y < 720; y += 80) canvas.drawLine(0,y,1280,y,paint);
            paint.setColor(Color.WHITE);
            canvas.drawRect(3,3,1277,717,paint);
            canvas.drawCircle(640,360,264,paint);
            paint.setStrokeWidth(10);
            paint.setColor(0xffffd260);
            float x = corner % 2 == 0 ? 8 : 1272, y = corner < 2 ? 8 : 712;
            canvas.drawLine(x,y,x+(x<640?110:-110),y,paint);
            canvas.drawLine(x,y,x,y+(y<360?110:-110),paint);
            canvas.restore();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xf0092034);
            canvas.drawRoundRect(264,278,1016,442,16,16,paint);
            paint.setColor(0xffffd260);
            canvas.drawText(NAMES[corner]+"   ·   "+draft.pair(corner)+(paired?"   ·   Paar":"   ·   Einzeln"),640,321,paint);
            paint.setColor(Color.WHITE);
            canvas.drawText(status,640,369,paint);
            canvas.drawText("Pfeile bewegen   ·   OK Optionen   ·   Zurück verwirft",640,415,paint);
        }
    }
}
