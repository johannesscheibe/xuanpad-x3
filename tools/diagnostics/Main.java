package de.lokal.beamercheckusb;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.media.tv.TvInputInfo;
import android.media.tv.TvInputManager;
import android.net.Uri;

import android.content.pm.*;
import android.os.*;
import android.provider.Settings;
import android.widget.*;
import java.io.*;
import java.util.*;

public class Main extends Activity {
    private final Map<String, Intent> menus = new LinkedHashMap<>();
    private final List<String> attempts = new ArrayList<>();
    private String pendingMenu;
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
        menus.put("Systemeinstellungen", new Intent(Settings.ACTION_SETTINGS));
        menus.put("Entwickleroptionen", new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS));
        menus.put("App-Verwaltung", new Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS));
        menus.put("Alle Apps", new Intent(Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS));
        menus.put("Startbildschirm (Home)", new Intent(Settings.ACTION_HOME_SETTINGS));
        menus.put("Bildschirm", new Intent(Settings.ACTION_DISPLAY_SETTINGS));
        menus.put("TV-Eingänge / HDMI", new Intent("android.settings.TV_INPUT_SETTINGS"));
        Button tests = new Button(this);
        tests.setText("Systemmenüs und App-Details prüfen");
        tests.setOnClickListener(v -> showMenus(menus));
        root.addView(tests);
        save = new Button(this);
        save.setText("BeamerCheck USB · Auf Wechselmedium speichern");
        save.setEnabled(false);
        save.setOnClickListener(v -> {
            save.setEnabled(false);
            save.setText("Speichere …");
            String snapshot = report + "\nMenüversuche\n" + android.text.TextUtils.join("\n", attempts);
            worker.execute(() -> {
                String result = export(snapshot);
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
        Button details = new Button(this);
        details.setText("System-App wählen und Schaltflächen prüfen");
        details.setEnabled(false);
        Map<String, Intent> packages = new TreeMap<>();
        details.setOnClickListener(v -> showMenus(packages));
        root.addView(details);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        worker.execute(() -> {
            String result = collect(packages);
            runOnUiThread(() -> {
                report = result;
                compact = result.replaceAll("(?m)^  .*\\n", "").replace("\n\n", "\n")
                    .replace("Angeforderte Berechtigungen (* = gewährt)\n", "");
                details.setEnabled(!packages.isEmpty());
                toggle.setEnabled(true);
                display.setText(result);
                save.setEnabled(true);
                tests.requestFocus();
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

    private void showMenus(Map<String, Intent> choices) {
        String[] names = choices.keySet().toArray(new String[0]);
        new AlertDialog.Builder(this)
            .setTitle("Nur ansehen, dann Zurück drücken")
            .setItems(names, (dialog, index) -> {
                String name = names[index];
                String result;
                try {
                    startActivity(choices.get(name));
                    pendingMenu = name;
                    return;
                } catch (ActivityNotFoundException e) {
                    result = "Kein Menü gefunden";
                } catch (SecurityException e) {
                    result = "Zugriff verweigert";
                }
                attempts.add(name + " · " + result);
                Toast.makeText(this, result, Toast.LENGTH_SHORT).show();
            }).show();
    }

    @Override protected void onResume() {
        super.onResume();
        if (pendingMenu == null) return;
        String name = pendingMenu;
        pendingMenu = null;
        String[] answers;
        if (!menus.containsKey(name)) {
            answers = new String[]{"Deaktivieren anwählbar", "Deaktivieren fehlt oder ist gesperrt",
                "Aktivieren anwählbar", "App-Details nicht geöffnet", "Unklar"};
        } else {
            answers = new String[]{"Menü geöffnet", "HDMI als Startquelle wählbar",
                "Letzte Quelle wählbar", "Keine Startquelle gefunden", "Falsches oder kein Menü", "Unklar"};
        }
        new AlertDialog.Builder(this)
            .setTitle("Was hast du gesehen? " + name)
            .setItems(answers, (dialog, index) -> attempts.add(name + " · " + answers[index]))
            .setOnCancelListener(dialog -> attempts.add(name + " · ungeprüft"))
            .show();
    }

    private String collect(Map<String, Intent> packages) {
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
        out.append("\n\nMenüziele beim Start (Zugriff ungeprüft)\n");
        for (Map.Entry<String, Intent> menu : menus.entrySet()) {
            android.content.ComponentName target = menu.getValue().resolveActivity(getPackageManager());
            out.append(menu.getKey()).append(" · ")
                .append(target == null ? "kein Ziel gefunden" : target.flattenToShortString()).append('\n');
        }
        out.append("HDMI-Eingänge laut Android-TV-Dienst: ");
        TvInputManager tv = getSystemService(TvInputManager.class);
        if (tv == null) {
            out.append("Dienst fehlt");
        } else {
            try {
                int count = 0;
                for (TvInputInfo input : tv.getTvInputList()) {
                    if (input.getType() == TvInputInfo.TYPE_HDMI) count++;
                }
                out.append(count);
            } catch (SecurityException | IllegalStateException e) {
                out.append("unbekannt");
            }
        }
        out.append("\nAuch bei 0 kann HDMI über das Herstellermenü funktionieren.")
           .append("\nIm TV-Menü nach Startquelle oder letzter Quelle suchen.")
           .append("\nIn App-Details prüfen, ob Deaktivieren verfügbar ist. Nichts ändern.");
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
                if ((p.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) != 0) {
                    out.append(" [System]");
                    packages.put(p.packageName, new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", p.packageName, null)));
                }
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

    private String export(String snapshot) {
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
            byte[] data = snapshot.getBytes(java.nio.charset.StandardCharsets.UTF_8);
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
