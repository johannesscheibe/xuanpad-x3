package de.lokal.beamercheckusb;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.media.tv.TvInputInfo;
import android.media.tv.TvInputManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.UserManager;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Main extends Activity {
    private static final String DEV_OPTIONS = "Entwickleroptionen";
    private static final String ADEVICE_DETAILS = "App-Details: com.smart.adevice";
    private static final String REMOTE_DETAILS = "App-Details: com.smart.remote.control";

    private final Map<String, Intent> targets = new LinkedHashMap<>();
    private final List<String> attempts = new ArrayList<>();
    private String pendingTarget;
    private Button lastButton;
    private TextView status;
    private Button save;
    private String report;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        float density = getResources().getDisplayMetrics().density;
        int pad = Math.round(28 * density);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#121212"));
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("BeamerCheck USB 1.2 · Nur ansehen, nichts ändern");
        title.setTextColor(Color.parseColor("#FFD600"));
        title.setTextSize(22);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(0, 0, 0, Math.round(14 * density));
        title.setFocusable(false);
        root.addView(title);

        targets.put(DEV_OPTIONS, new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS));
        targets.put("App-Verwaltung", new Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS));
        targets.put("Alle Apps", new Intent(Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS));
        targets.put("Systemeinstellungen", new Intent(Settings.ACTION_SETTINGS));
        targets.put(ADEVICE_DETAILS, appDetailsIntent("com.smart.adevice"));
        targets.put(REMOTE_DETAILS, appDetailsIntent("com.smart.remote.control"));

        Button firstButton = null;
        for (Map.Entry<String, Intent> entry : targets.entrySet()) {
            if (entry.getValue().resolveActivity(getPackageManager()) == null) continue;
            String name = entry.getKey();
            Intent intent = entry.getValue();
            Button button = makeButton(name, density);
            button.setOnClickListener(v -> launchTarget(name, intent, button));
            root.addView(button);
            if (firstButton == null) firstButton = button;
        }

        save = makeButton("Lese Systemdaten …", density);
        save.setEnabled(false);
        save.setOnClickListener(v -> {
            save.setEnabled(false);
            save.setText("Speichere …");
            String snapshot = report + "\nMenüversuche\n" + TextUtils.join("\n", attempts);
            worker.execute(() -> {
                String result = export(snapshot);
                runOnUiThread(() -> {
                    save.setText(result);
                    save.setEnabled(true);
                    save.requestFocus();
                    updateStatus(result);
                });
            });
        });
        root.addView(save);

        status = new TextView(this);
        status.setTextColor(Color.parseColor("#E0E0E0"));
        status.setTextSize(16);
        status.setPadding(0, Math.round(14 * density), 0, 0);
        status.setFocusable(false);
        status.setText("Gelb markiert = aktuell gewählt. Nach jedem Test Zurück drücken.");
        root.addView(status);

        setContentView(scroll);
        final Button initialFocus = firstButton;
        if (initialFocus != null) initialFocus.requestFocus();

        worker.execute(() -> {
            String result = collect();
            runOnUiThread(() -> {
                report = result;
                save.setText("Bericht auf USB-Stick speichern");
                save.setEnabled(true);
                if (initialFocus == null) save.requestFocus();
            });
        });
    }

    private Intent appDetailsIntent(String pkg) {
        return new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", pkg, null));
    }

    private Button makeButton(String label, float density) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(20);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        int hPad = Math.round(20 * density);
        int vPad = Math.round(14 * density);
        button.setPadding(hPad, vPad, hPad, vPad);
        button.setFocusable(true);
        button.setFocusableInTouchMode(false);
        button.setBackground(buttonBackground(density));
        button.setTextColor(buttonTextColors());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = Math.round(10 * density);
        button.setLayoutParams(params);
        return button;
    }

    private StateListDrawable buttonBackground(float density) {
        int radius = Math.round(8 * density);
        GradientDrawable focused = new GradientDrawable();
        focused.setColor(Color.parseColor("#FFD600"));
        focused.setStroke(Math.round(4 * density), Color.WHITE);
        focused.setCornerRadius(radius);

        GradientDrawable disabled = new GradientDrawable();
        disabled.setColor(Color.parseColor("#1E1E1E"));
        disabled.setStroke(Math.round(2 * density), Color.parseColor("#3A3A3A"));
        disabled.setCornerRadius(radius);

        GradientDrawable normal = new GradientDrawable();
        normal.setColor(Color.parseColor("#2A2A2A"));
        normal.setStroke(Math.round(2 * density), Color.parseColor("#555555"));
        normal.setCornerRadius(radius);

        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_focused}, focused);
        states.addState(new int[]{android.R.attr.state_pressed}, focused);
        states.addState(new int[]{-android.R.attr.state_enabled}, disabled);
        states.addState(new int[]{}, normal);
        return states;
    }

    private ColorStateList buttonTextColors() {
        return new ColorStateList(
            new int[][]{
                new int[]{android.R.attr.state_focused},
                new int[]{android.R.attr.state_pressed},
                new int[]{-android.R.attr.state_enabled},
                new int[]{}
            },
            new int[]{
                Color.parseColor("#111111"),
                Color.parseColor("#111111"),
                Color.parseColor("#777777"),
                Color.WHITE
            }
        );
    }

    private void launchTarget(String name, Intent intent, Button source) {
        lastButton = source;
        String error;
        try {
            startActivity(intent);
            pendingTarget = name;
            return;
        } catch (ActivityNotFoundException e) {
            error = "Kein Menü gefunden";
        } catch (SecurityException e) {
            error = "Zugriff verweigert";
        }
        attempts.add(name + " · " + error);
        updateStatus(name + " · " + error);
    }

    @Override protected void onResume() {
        super.onResume();
        if (pendingTarget == null) return;
        String name = pendingTarget;
        pendingTarget = null;
        String[] answers;
        if (DEV_OPTIONS.equals(name)) {
            answers = new String[]{
                "Geöffnet · USB-Debugging sichtbar",
                "Geöffnet · kein USB-Debugging",
                "Nicht geöffnet oder sofort zu",
                "Unklar"
            };
        } else if (ADEVICE_DETAILS.equals(name) || REMOTE_DETAILS.equals(name)) {
            answers = new String[]{
                "Deaktivieren anwählbar",
                "Deaktivieren fehlt oder gesperrt",
                "App-Details nicht geöffnet",
                "Unklar"
            };
        } else {
            answers = new String[]{
                "Menü geöffnet",
                "Nicht geöffnet oder sofort zu",
                "Unklar"
            };
        }
        showChoiceDialog(name, answers);
    }

    private void showChoiceDialog(String name, String[] answers) {
        float density = getResources().getDisplayMetrics().density;
        int pad = Math.round(20 * density);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundColor(Color.parseColor("#121212"));
        box.setPadding(pad, pad, pad, pad);

        TextView heading = new TextView(this);
        heading.setText("Was hast du gesehen?\n" + name);
        heading.setTextColor(Color.parseColor("#FFD600"));
        heading.setTextSize(20);
        heading.setTypeface(Typeface.DEFAULT_BOLD);
        heading.setPadding(0, 0, 0, Math.round(14 * density));
        heading.setFocusable(false);
        box.addView(heading);

        AlertDialog dialog = new AlertDialog.Builder(this)
            .setView(box)
            .setOnCancelListener(d -> {
                attempts.add(name + " · ungeprüft");
                updateStatus(name + " · ungeprüft");
                if (lastButton != null) lastButton.requestFocus();
            })
            .create();

        Button first = null;
        for (String answer : answers) {
            Button choice = makeButton(answer, density);
            choice.setOnClickListener(v -> {
                attempts.add(name + " · " + answer);
                updateStatus(name + " · " + answer);
                dialog.dismiss();
                if (lastButton != null) lastButton.requestFocus();
            });
            box.addView(choice);
            if (first == null) first = choice;
        }
        dialog.show();
        if (first != null) first.requestFocus();
    }

    private void updateStatus(String latest) {
        StringBuilder text = new StringBuilder("Letzte Aktion: ").append(latest);
        if (!attempts.isEmpty()) {
            text.append("\n\nProtokoll (").append(attempts.size()).append("):");
            int start = Math.max(0, attempts.size() - 6);
            for (int i = start; i < attempts.size(); i++) {
                text.append("\n- ").append(attempts.get(i));
            }
        }
        status.setText(text.toString());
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
        out.append("\n\nMenüziele beim Start (Zugriff ungeprüft)\n");
        for (Map.Entry<String, Intent> target : targets.entrySet()) {
            ComponentName resolved = target.getValue().resolveActivity(getPackageManager());
            out.append(target.getKey()).append(" · ")
                .append(resolved == null ? "kein Ziel gefunden" : resolved.flattenToShortString()).append('\n');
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
        List<PackageInfo> apps;
        try {
            apps = getPackageManager().getInstalledPackages(PackageManager.GET_PERMISSIONS);
        } catch (RuntimeException e) {
            return out + "\nPaketliste nicht verfügbar";
        }
        Collections.sort(apps, (a, b) -> a.packageName.compareTo(b.packageName));
        out.append("\n\nSichtbare Pakete: ").append(apps.size())
           .append("\nAngeforderte Berechtigungen (* = gewährt)\n");
        for (PackageInfo p : apps) {
            out.append("\n").append(p.packageName).append("  ").append(p.versionName);
            if (p.applicationInfo != null) {
                if ((p.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) != 0) {
                    out.append(" [System]");
                }
                if (!p.applicationInfo.enabled) out.append(" [deaktiviert]");
            }
            out.append('\n');
            if (p.requestedPermissions == null) continue;
            for (int i = 0; i < p.requestedPermissions.length; i++) {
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
            byte[] data = snapshot.getBytes(StandardCharsets.UTF_8);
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
