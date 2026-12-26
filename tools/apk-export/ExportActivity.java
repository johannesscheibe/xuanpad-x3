package de.lokal.beamerbackup;

import android.app.Activity;
import android.content.pm.ApplicationInfo;
import android.os.Bundle;
import android.os.Environment;
import android.widget.*;
import java.io.*;
import java.util.*;

public class ExportActivity extends Activity {
    private Button start;
    private TextView status;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(android.view.Gravity.CENTER);
        start = new Button(this);
        start.setText("System-APKs auf USB sichern");
        status = new TextView(this);
        status.setTextSize(20);
        status.setGravity(android.view.Gravity.CENTER);
        status.setText("Nur lesbare System-APKs und Prüfsummen. Keine App-Daten.\nBitte nur einen USB-Stick anschließen.");
        root.addView(start);
        root.addView(status);
        setContentView(root);
        start.requestFocus();
        start.setOnClickListener(v -> {
            start.setEnabled(false);
            getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            status.setText("Prüfe Speicher …");
            new Thread(() -> {
                try {
                    show(export());
                } catch (IOException | RuntimeException e) {
                    show("Export abgebrochen. Speicherplatz und Stick prüfen.");
                } finally {
                    runOnUiThread(() -> {
                        getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                        start.setEnabled(true);
                        start.requestFocus();
                    });
                }
            }).start();
        });
    }

    private void show(String text) {
        runOnUiThread(() -> status.setText(text));
    }

    private String export() throws IOException {
        File target = null;
        for (File dir : getExternalFilesDirs(null)) {
            if (dir == null || !Environment.MEDIA_MOUNTED.equals(Environment.getExternalStorageState(dir))
                    || !Environment.isExternalStorageRemovable(dir)) continue;
            if (target != null) return "Bitte nur ein Wechselmedium anschließen.";
            target = dir;
        }
        if (target == null) return "Kein beschreibbares Wechselmedium gefunden.";
        Map<String, File> files = new TreeMap<>();
        for (ApplicationInfo app : getPackageManager().getInstalledApplications(0)) {
            if ((app.flags & ApplicationInfo.FLAG_SYSTEM) == 0) continue;
            files.put(app.packageName + ".apk", new File(app.sourceDir));
            if (app.splitSourceDirs != null) {
                for (int i = 0; i < app.splitSourceDirs.length; i++)
                    files.put(app.packageName + "-split-" + i + ".apk", new File(app.splitSourceDirs[i]));
            }
        }
        long size = 0;
        for (File f : files.values()) size += f.length();
        if (target.getUsableSpace() < size + 8L * 1024 * 1024) return "Zu wenig freier Speicher auf dem Stick.";
        File folder = new File(target, "APKs-" + System.currentTimeMillis());
        if (!folder.mkdir()) throw new IOException();
        int copied = 0, skipped = 0;
        try (Writer sums = new FileWriter(new File(folder, "SHA256SUMS"));
             Writer errors = new FileWriter(new File(folder, "Fehler.txt"))) {
            for (Map.Entry<String, File> item : files.entrySet()) {
                show((copied + skipped + 1) + " / " + files.size() + " · Stick eingesteckt lassen\n" + item.getKey());
                String line;
                try {
                    line = Backup.copy(item.getValue(), new File(folder, item.getKey()));
                } catch (IOException | SecurityException e) {
                    errors.write(item.getKey() + " " + e.getClass().getSimpleName() + "\n");
                    skipped++;
                    continue;
                }
                sums.write(line + "\n");
                copied++;
            }
        }
        return copied + " APKs gespeichert · " + skipped + " Fehler\n" + folder.getAbsolutePath();
    }
}
