package de.lokal.beamercheckusb;

import android.app.Activity;

import android.content.pm.*;
import android.os.*;
import android.provider.Settings;
import android.widget.*;
import java.io.*;
import java.util.*;

public class Main extends Activity {
    private TextView display;
    private Button save;
    private String report;
    private String compact;
    private final java.util.concurrent.ExecutorService worker =
        java.util.concurrent.Executors.newSingleThreadExecutor();

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(28 * getResources().getDisplayMetrics().density);
        root.setPadding(pad, pad, pad, pad);
        save = new Button(this);
        save.setText("BeamerCheck USB · Auf Wechselmedium speichern");
        save.setEnabled(false);
        save.setOnClickListener(v -> {
            save.setEnabled(false);
            save.setText("Speichere …");
            worker.execute(() -> {
                String result = export();
                runOnUiThread(() -> {
                    save.setText(result);
                    save.setEnabled(true);
                    save.requestFocus();
                });
            });
        });
        root.addView(save);
        ScrollView scroll = new ScrollView(this);
        display = new TextView(this);
        display.setTextSize(18);
        display.setText("Lese Systemdaten …");
        scroll.addView(display);
        Button toggle = new Button(this);
        toggle.setText("Paketnamen ohne Berechtigungen anzeigen");
        toggle.setEnabled(false);
        toggle.setOnClickListener(v -> {
            boolean brief = !toggle.isSelected();
            toggle.setSelected(brief);
            toggle.setText(brief ? "Alle Details anzeigen" : "Paketnamen ohne Berechtigungen anzeigen");
            display.setText(brief ? compact : report);
            scroll.scrollTo(0, 0);
        });
        root.addView(toggle);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        worker.execute(() -> {
            String result = collect();
            runOnUiThread(() -> {
                report = result;
                compact = result.replaceAll("(?m)^  .*\\n", "").replace("\n\n", "\n")
                    .replace("Angeforderte Berechtigungen (* = gewährt)\n", "");
                toggle.setEnabled(true);
                display.setText(result);
                save.setEnabled(true);
                save.requestFocus();
            });
        });
    }

    private String setting(String name, boolean secure) {
        try {
            String value = secure ? Settings.Secure.getString(getContentResolver(), name)
                                  : Settings.Global.getString(getContentResolver(), name);
            return value == null ? "unbekannt" : value;
        } catch (SecurityException e) {
            return "Zugriff verweigert";
        }
    }

    private String collect() {
        StringBuilder out = new StringBuilder("1 = ja   ·   0 = nein\n");
        for (String key : new String[]{"device_provisioned", "user_setup_complete",
                "development_settings_enabled", "adb_enabled"}) {
            out.append(key).append(" = ").append(setting(key, key.equals("user_setup_complete"))).append('\n');
        }
        UserManager users = getSystemService(UserManager.class);
        out.append("Debugging per Richtlinie gesperrt = ");
        try {
            out.append(users.hasUserRestriction(UserManager.DISALLOW_DEBUGGING_FEATURES) ? "ja" : "nein");
        } catch (SecurityException e) {
            out.append("unbekannt");
        }
        out.append("\n\n").append(Build.MODEL).append(" · Android ").append(Build.VERSION.RELEASE)
           .append(" · Patch ").append(Build.VERSION.SECURITY_PATCH)
           .append("\nBoard ").append(Build.BOARD).append(" · Hardware ").append(Build.HARDWARE)
           .append("\nBuild ").append(Build.DISPLAY).append(" · ").append(Build.TYPE);
        List<PackageInfo> apps;
        try {
            apps = getPackageManager().getInstalledPackages(PackageManager.GET_PERMISSIONS);
        } catch (RuntimeException e) {
            return out + "\nPaketliste nicht verfügbar";
        }
        Collections.sort(apps, (a,b) -> a.packageName.compareTo(b.packageName));
        out.append("\n\nSichtbare Pakete: ").append(apps.size())
           .append("\nAngeforderte Berechtigungen (* = gewährt)\n");
        for (PackageInfo p : apps) {
            out.append("\n").append(p.packageName).append("  ").append(p.versionName);
            if (p.applicationInfo != null) {
                if ((p.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) != 0) out.append(" [System]");
                if (!p.applicationInfo.enabled) out.append(" [deaktiviert]");
            }
            out.append('\n');
            if (p.requestedPermissions == null) continue;
            for (int i=0; i<p.requestedPermissions.length; i++) {
                boolean granted = p.requestedPermissionsFlags != null &&
                    (p.requestedPermissionsFlags[i] & PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0;
                out.append(granted ? "  * " : "    ").append(p.requestedPermissions[i]).append('\n');
            }
        }
        return out.toString();
    }

    private String export() {
        try {
            File target = null;
            for (File dir : getExternalFilesDirs(null)) {
                if (dir == null || !Environment.MEDIA_MOUNTED.equals(Environment.getExternalStorageState(dir))
                        || !Environment.isExternalStorageRemovable(dir)) continue;
                if (target != null) return "Nur einen Stick anschließen und erneut drücken";
                target = dir;
            }
            if (target == null) return "Kein Wechselmedium für die App verfügbar · Erneut versuchen";
            File file = File.createTempFile("BeamerCheck-", ".txt", target);
            byte[] data = report.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            try (FileOutputStream stream = new FileOutputStream(file)) {
                stream.write(data);
                stream.getFD().sync();
            }
            if (file.length() != data.length) return "Datei unvollständig · Erneut versuchen";
            return "Gespeichert · " + file.getAbsolutePath();
        } catch (IOException | RuntimeException e) {
            return "Schreiben fehlgeschlagen · Erneut versuchen";
        }
    }

    @Override protected void onDestroy() {
        worker.shutdown();
        super.onDestroy();
    }
}
