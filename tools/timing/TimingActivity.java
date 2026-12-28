package de.lokal.timing;

import android.os.Bundle;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.ViewTreeObserver;
import android.widget.TextView;
import de.lokal.x3home.HomeActivity;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

public class TimingActivity extends HomeActivity {
    @Override protected void onCreate(Bundle state) {
        long created = SystemClock.elapsedRealtime();
        super.onCreate(state);
        long started = android.os.Process.getStartElapsedRealtime();
        TextView result = new TextView(this);
        result.setTextSize(TypedValue.COMPLEX_UNIT_PX, getResources().getDisplayMetrics().heightPixels / 30f);
        result.setTextColor(0xFFFFC247);
        result.setMinLines(4);
        content.addView(result);
        content.getViewTreeObserver().addOnDrawListener(new ViewTreeObserver.OnDrawListener() {
            boolean measured;

            @Override public void onDraw() {
                if (measured) return;
                measured = true;
                long drawn = SystemClock.elapsedRealtime();
                result.post(() -> {
                    content.getViewTreeObserver().removeOnDrawListener(this);
                    String timing = "Systemstart bis App-Prozess: " + started + " ms"
                        + "\nProzess bis onCreate: " + (created - started) + " ms"
                        + "     onCreate bis Zeichnen: " + (drawn - created) + " ms";
                    result.setText(timing);
                    new Thread(() -> {
                        String info = "\nHOME-Unterstützung: " + property("ro.sys.bootapp.support_home")
                            + "\nHOME-Ziel laut Firmware: " + property("ro.sys.force.launcher");
                        result.post(() -> result.setText(timing + info));
                    }).start();
                });
            }
        });
    }

    private static String property(String name) {
        try {
            Process process = new ProcessBuilder("/system/bin/getprop", name).start();
            try (BufferedReader in = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String value = in.readLine();
                if (value != null && !value.isEmpty()) return value;
            }
        } catch (IOException | SecurityException e) {
            return "Zugriff fehlgeschlagen";
        }
        return "unbekannt";
    }
}
