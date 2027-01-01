package de.lokal.plus;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public class PlusActivity extends Activity {
    private static final String SELECTED = "selected";
    private static final String USE_ORIGINAL = "Nutze das Originalmenü.";

    private static final int STORAGE_REQUEST = 1;
    private static final int SOURCES_REQUEST = 2;
    private static final int[] HOME_DELAYS = {100, 450, 0};

    private static final int INK = Color.parseColor("#06182B");
    private static final int LIGHT = Color.parseColor("#F8FCFF");
    private static final int YELLOW = Color.parseColor("#FFDB66");
    private static final int BLUE = Color.parseColor("#1F62B0");
    private static final int BLUE_SOFT = Color.parseColor("#2A5590");
    private static final int BLUE_GLOW = Color.parseColor("#A9D3FF");
    private static final int TEAL = Color.parseColor("#0C7A72");
    private static final int TEAL_SOFT = Color.parseColor("#13665F");
    private static final int TEAL_GLOW = Color.parseColor("#9CEBDA");

    private float unit;
    private int selected;
    private int entryCount;
    private TextView heading;
    private TextView help;
    private AlertDialog progress;
    private HdmiScreen hdmiScreen;
    private View updateEntry;
    private boolean resumed;
    private boolean checkingUpdate;
    private int delay;
    private final Handler handler = new Handler();
    private final Runnable returnHome = () -> launch(new Intent(this, PlusActivity.class)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP), USE_ORIGINAL);
    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (delay > 0 && Intent.ACTION_CLOSE_SYSTEM_DIALOGS.equals(intent.getAction())
                    && "homekey".equals(intent.getStringExtra("reason"))) {
                handler.removeCallbacks(returnHome);
                handler.postDelayed(returnHome, delay);
            }
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        DisplayMetrics screen = getResources().getDisplayMetrics();
        unit = Math.min(screen.widthPixels / 1280f, screen.heightPixels / 720f);

        LinearLayout device = column();
        View usb = source(device, "USB", "USB-Medien", "OK für Videos. OK halten für Dateien und APKs.",
            image("usb", BLUE_GLOW, BLUE),
            new FrameLayout.LayoutParams(px(340), px(280), Gravity.END | Gravity.BOTTOM),
            BLUE, () -> startActivity(new Intent(this, UsbActivity.class)));
        usb.setOnLongClickListener(view -> {
            openApp("com.hisilicon.explorer");
            return true;
        });
        LinearLayout deviceRow = row(device);
        View diagnostics = option(deviceRow, label("Diagnose"), "Diagnose",
            "Zeigt USB, ADB, HDMI und Systemdaten. Export auf USB möglich.", "diagnostics",
            BLUE_SOFT, BLUE_GLOW, BLUE, this::readDiagnostics);
        option(deviceRow, label("Start-App"), "Start-App",
            "Legt fest, welche App nach dem Einschalten erscheint.", "start_app",
            BLUE_SOFT, BLUE_GLOW, BLUE,
            () -> openSetting("com.smart.setting.ejian.BootStartActivity"));
        View apps = option(deviceRow, label("Apps"), "Apps verwalten",
            "OK öffnet die App-Liste. OK halten für Herstellerdienste.", "apps",
            BLUE_SOFT, BLUE_GLOW, BLUE,
            () -> launch(new Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS), USE_ORIGINAL));
        apps.setOnLongClickListener(view -> {
            showVendorApps();
            return true;
        });
        View original = option(deviceRow, label("Original"), "Originalmenü",
            "OK öffnet das Originalmenü. OK halten für die Home-Taste.", "original",
            BLUE_SOFT, BLUE_GLOW, BLUE,
            () -> launch(new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .setClassName("com.launcher", "com.launcher.MainActivity")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                "Halte OK auf Original, wähle Aus und drücke Home."));
        original.setOnLongClickListener(view -> {
            showHomeSettings();
            return true;
        });

        LinearLayout picture = column();
        FrameLayout.LayoutParams portParams = new FrameLayout.LayoutParams(
            px(300), px(150), Gravity.END | Gravity.TOP);
        portParams.setMargins(0, px(28), px(28), 0);
        View hdmi = source(picture, "HDMI", "HDMI und Quellen", "OK öffnet HDMI. OK halten für die Quellenwahl.",
            image("hdmi", TEAL_GLOW, TEAL), portParams,
            TEAL, () -> {
                hdmiScreen = new HdmiScreen(this);
                hdmiScreen.show();
            });
        hdmi.setOnLongClickListener(view -> {
            launch(new Intent("project.action.source").setPackage("com.smart.mware"), "Nutze die Quellentaste.");
            return true;
        });
        LinearLayout pictureRow = row(picture);
        View projector = option(pictureRow, label("Fokus"), "Fokus",
            "Mit ↑ und ↓ scharfstellen. OK halten für Projektoreinstellungen.", "projector",
            TEAL_SOFT, TEAL_GLOW, TEAL, () -> startActivity(new Intent(this, ProjectionActivity.class)));
        projector.setOnLongClickListener(v -> {
            openApp("com.smart.setting");
            return true;
        });
        View keystone = option(pictureRow, label("Trapez"), "Trapezkorrektur",
            "OK öffnet das Raster. OK halten für die direkte Korrektur.", "keystone",
            TEAL_SOFT, TEAL_GLOW, TEAL,
            () -> startActivity(new Intent(this, ProjectionActivity.class).putExtra("grid", true)));
        keystone.setOnLongClickListener(v -> {
            launch(ProjectionActivity.keystone(), USE_ORIGINAL);
            return true;
        });
        View studio = option(pictureRow, label("Bild + Ton"), "Bild und Ton",
            "OK öffnet das Testbild. OK halten für das Originalmenü.", "picture_mode",
            TEAL_SOFT, TEAL_GLOW, TEAL,
            () -> startActivity(new Intent(this, StudioActivity.class)));
        studio.setOnLongClickListener(view -> {
            openSetting("project.setting.action.picture_mode");
            return true;
        });

        usb.setNextFocusDownId(diagnostics.getId());
        diagnostics.setNextFocusUpId(usb.getId());
        hdmi.setNextFocusDownId(projector.getId());

        LinearLayout main = new LinearLayout(this);
        main.setClipChildren(false);
        main.addView(device, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.MATCH_PARENT, 672));
        LinearLayout.LayoutParams pictureParams = new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.MATCH_PARENT, 500);
        pictureParams.leftMargin = px(28);
        main.addView(picture, pictureParams);

        LinearLayout root = column();
        root.setClipToPadding(false);
        root.setPadding(px(40), px(28), px(40), px(36));
        root.addView(header(), new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, px(128)));
        root.addView(main, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        setContentView(root);
        usb.setNextFocusUpId(updateEntry.getId());
        hdmi.setNextFocusUpId(updateEntry.getId());
        updateEntry.setNextFocusDownId(hdmi.getId());

        setDelay(getPreferences(MODE_PRIVATE).getInt("delay", isPreview() ? 0 : 100));
        selected = state == null ? usb.getId() : state.getInt(SELECTED);
    }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        findViewById(selected).requestFocusFromTouch();
    }

    @Override protected void onPause() {
        resumed = false;
        if (hdmiScreen != null && hdmiScreen.isShowing()) hdmiScreen.dismiss();
        super.onPause();
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (hdmiScreen != null && hdmiScreen.isShowing()) hdmiScreen.dismiss();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt(SELECTED, selected);
    }

    private View header() {
        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        titleRow.setClipChildren(false);
        heading = text("", 50, "sans-serif-black");
        heading.setIncludeFontPadding(false);
        titleRow.addView(heading, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        LinearLayout.LayoutParams markParams = new LinearLayout.LayoutParams(px(44), px(44));
        markParams.rightMargin = px(12);
        titleRow.addView(image("mark", LIGHT, LIGHT), markParams);
        titleRow.addView(text(isPreview() ? "X3 Vorschau" : "X3 Plus", 32, "sans-serif-medium"));
        updateEntry = updateButton();
        LinearLayout.LayoutParams updateParams = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, px(60));
        updateParams.leftMargin = px(24);
        titleRow.addView(updateEntry, updateParams);

        help = text("", 30, "sans-serif-medium");
        help.setGravity(Gravity.CENTER_VERTICAL);
        help.setSingleLine();
        help.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);

        LinearLayout header = column();
        header.addView(titleRow);
        header.addView(help, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, px(46)));
        return header;
    }

    private boolean isPreview() {
        return "de.lokal.x3preview".equals(getPackageName());
    }

    private View updateButton() {
        LinearLayout button = new LinearLayout(this);
        button.setGravity(Gravity.CENTER_VERTICAL);
        button.setPadding(px(18), 0, px(20), 0);
        if (isPreview()) {
            button.addView(label("Beenden"));
            entry(button, "Vorschau beenden", "Schließt die Vorschau.", BLUE_SOFT, 18, 1.06f, this::finish);
            return button;
        }
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(px(34), px(34));
        iconParams.rightMargin = px(12);
        button.addView(image("update", BLUE_GLOW, BLUE), iconParams);
        button.addView(label("Update"));
        entry(button, "X3 Plus aktualisieren",
            "Installiert " + UsbUpdate.FILE_NAME + " vom USB-Stick. Aktuell ist Version "
                + UsbUpdate.installed(this, 0).versionName + ".",
            BLUE_SOFT, 18, 1.06f, this::startUpdate);
        return button;
    }

    private View source(LinearLayout parent, String label, String name, String description,
                        ImageView illustration, FrameLayout.LayoutParams illustrationParams,
                        int fill, Runnable action) {
        FrameLayout tile = new FrameLayout(this);
        tile.addView(illustration, illustrationParams);
        TextView title = text(label, 100, "sans-serif-black");
        title.setIncludeFontPadding(false);
        FrameLayout.LayoutParams titleParams = new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.START | Gravity.BOTTOM);
        titleParams.setMargins(px(28), 0, 0, px(12));
        tile.addView(title, titleParams);
        entry(tile, name, description, fill, 24, 1.02f, action);
        parent.addView(tile, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 8));
        return tile;
    }

    private View option(LinearLayout parent, TextView label, String name, String description,
                        String icon, int fill, int glow, int focusedIcon, Runnable action) {
        LinearLayout tile = column();
        tile.setGravity(Gravity.CENTER);
        tile.addView(image(icon, glow, focusedIcon), new LinearLayout.LayoutParams(px(84), px(84)));
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        labelParams.topMargin = px(14);
        tile.addView(label, labelParams);
        entry(tile, name, description, fill, 18, 1.06f, action);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.MATCH_PARENT, 1);
        if (parent.getChildCount() > 0) params.leftMargin = px(12);
        parent.addView(tile, params);
        return tile;
    }

    private void entry(View tile, String name, String description, int fill, int radius,
                       float focusedScale, Runnable action) {
        tile.setId(++entryCount);
        tile.setContentDescription(name);
        tile.setTag(description);
        tile.setBackground(background(fill, radius));
        tile.setFocusable(true);
        tile.setOnFocusChangeListener((view, focused) -> {
            if (focused) {
                selected = view.getId();
                showHelp();
            }
            float scale = focused ? focusedScale : 1;
            view.animate().scaleX(scale).scaleY(scale).setDuration(120);
        });
        tile.setOnClickListener(view -> {
            selected = view.getId();
            action.run();
        });
    }

    private void showHelp() {
        View entry = findViewById(selected);
        heading.setText(entry.getContentDescription());
        help.setText((String) entry.getTag());
        help.setTextColor(LIGHT);
        help.setBackground(null);
        help.setPadding(0, 0, 0, 0);
    }

    private void showError(String message) {
        help.setText(message);
        help.setTextColor(INK);
        help.setBackground(slab(YELLOW, 10));
        help.setPadding(px(16), 0, px(16), 0);
    }

    private void readDiagnostics() {
        AlertDialog loading = new AlertDialog.Builder(this)
            .setMessage("Lese Systemdaten …").show();
        progress = loading;
        new Thread(() -> {
            Diagnostics report = new Diagnostics(getApplicationContext());
            runOnUiThread(() -> {
                if (!loading.isShowing()) return;
                loading.dismiss();
                if (resumed) showDiagnostics(report);
            });
        }).start();
    }

    private void showDiagnostics(Diagnostics report) {
        String[] sections = {"USB und ADB", "Android-Einrichtung", "Systeminformationen",
            "HDMI und Quellen", "Bericht auf USB speichern"};
        String[] pages = {report.usb, report.setup, report.system, report.sources};
        new AlertDialog.Builder(this)
            .setTitle("Diagnose")
            .setItems(sections, (dialog, index) -> {
                if (index < pages.length) {
                    showDiagnosticPage(report, sections[index], pages[index]);
                } else {
                    exportDiagnostics(report);
                }
            })
            .setNegativeButton("Schließen", null)
            .show();
    }

    private void showDiagnosticPage(Diagnostics report, String title, String message) {
        new AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("Zurück", (dialog, button) -> showDiagnostics(report))
            .setOnCancelListener(dialog -> showDiagnostics(report))
            .show();
    }

    private void exportDiagnostics(Diagnostics report) {
        AlertDialog saving = new AlertDialog.Builder(this)
            .setMessage("Speichere Bericht …").setCancelable(false).show();
        progress = saving;
        new Thread(() -> {
            String result = report.export(getApplicationContext());
            runOnUiThread(() -> {
                if (!saving.isShowing()) return;
                saving.dismiss();
                if (resumed) showDiagnosticPage(report, "USB-Export", result);
            });
        }).start();
    }

    private void startUpdate() {
        if (checkingUpdate) return;
        if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, STORAGE_REQUEST);
            return;
        }
        checkingUpdate = true;
        showHelp();
        help.setText("Prüfe " + UsbUpdate.FILE_NAME + " auf dem Stick …");
        new Thread(() -> {
            String error = null;
            try {
                UsbUpdate.prepare(this);
            } catch (UsbUpdate.Rejected e) {
                error = e.getMessage();
            } catch (SecurityException e) {
                error = "Zugriff verweigert. Öffne X3-Plus.apk im USB-Dateimanager.";
            }
            String result = error;
            runOnUiThread(() -> finishUpdateCheck(result));
        }).start();
    }

    private void finishUpdateCheck(String error) {
        checkingUpdate = false;
        boolean userMovedOn = !resumed || selected != updateEntry.getId();
        if (userMovedOn) {
            showHelp();
        } else if (error != null) {
            showError(error);
        } else if (getPackageManager().canRequestPackageInstalls()) {
            launch(new Intent(Intent.ACTION_INSTALL_PACKAGE)
                .setDataAndType(UpdateProvider.APK, UpdateProvider.MIME_TYPE)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
                "Öffne " + UsbUpdate.FILE_NAME + " über USB.");
        } else {
            openSourceSettings();
        }
    }

    private void openSourceSettings() {
        Intent[] screens = {
            new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.fromParts("package", getPackageName(), null)),
            new Intent(Settings.ACTION_SECURITY_SETTINGS)
        };
        for (Intent screen : screens) {
            try {
                startActivityForResult(screen, SOURCES_REQUEST);
                return;
            } catch (ActivityNotFoundException | SecurityException e) {
                continue;
            }
        }
        showError("Erlaube X3 Plus in den Einstellungen „Unbekannte Quellen“.");
    }

    @Override public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        if (request != STORAGE_REQUEST) return;
        if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
            startUpdate();
        } else {
            showError("Speicherzugriff fehlt. Erlaube ihn unter Apps bei X3 Plus.");
        }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        if (request != SOURCES_REQUEST) return;
        if (getPackageManager().canRequestPackageInstalls()) {
            startUpdate();
        } else {
            showError("Erlaube X3 Plus das Installieren und drücke erneut Update.");
        }
    }

    private void showVendorApps() {
        String[] packages = {"com.smart.adevice", "com.smart.remote.control"};
        String[] labels = new String[packages.length];
        for (int i = 0; i < packages.length; i++) {
            String state;
            try {
                boolean enabled = getPackageManager().getApplicationInfo(packages[i], 0).enabled;
                state = enabled ? "aktiviert" : "deaktiviert";
            } catch (PackageManager.NameNotFoundException e) {
                state = "nicht gefunden";
            }
            labels[i] = packages[i] + " · " + state;
        }
        new AlertDialog.Builder(this)
            .setTitle("Herstellerdienste · App-Details öffnen")
            .setItems(labels, (dialog, index) -> {
                Uri uri = Uri.fromParts("package", packages[index], null);
                launch(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri),
                    "Öffne die App-Liste mit einem kurzen Druck auf OK.");
            })
            .setNegativeButton("Zurück", null)
            .show();
    }

    private void openSetting(String action) {
        launch(new Intent(action).setPackage("com.smart.setting"), USE_ORIGINAL);
    }

    private void openApp(String packageName) {
        PackageManager packages = getPackageManager();
        Intent intent = packages.getLaunchIntentForPackage(packageName);
        if (intent == null) intent = packages.getLeanbackLaunchIntentForPackage(packageName);
        if (intent == null) {
            showError(missingReason(packageName));
            return;
        }
        launch(intent, USE_ORIGINAL);
    }

    private String missingReason(String packageName) {
        try {
            boolean enabled = getPackageManager().getApplicationInfo(packageName, 0).enabled;
            return packageName + (enabled
                ? " hat keinen Startbildschirm."
                : " ist deaktiviert. Aktiviere die App unter Apps.");
        } catch (PackageManager.NameNotFoundException e) {
            return packageName + " ist nicht installiert.";
        }
    }

    private void launch(Intent intent, String recovery) {
        try {
            startActivity(intent);
            showHelp();
        } catch (ActivityNotFoundException e) {
            showError("Das Menü fehlt auf diesem Gerät. " + recovery);
        } catch (SecurityException e) {
            showError("Das Menü ist für X3 Plus gesperrt. " + recovery);
        }
    }

    private void showHomeSettings() {
        int checked = delay == 100 ? 0 : delay == 450 ? 1 : 2;
        new AlertDialog.Builder(this)
            .setTitle("Rückkehr zu X3 Plus per Home-Taste")
            .setSingleChoiceItems(new String[]{"100 ms", "450 ms", "Aus"}, checked, (dialog, index) -> {
                setDelay(HOME_DELAYS[index]);
                getPreferences(MODE_PRIVATE).edit().putInt("delay", delay).apply();
                dialog.dismiss();
            })
            .setNegativeButton("Zurück", null)
            .show();
    }

    private void setDelay(int next) {
        handler.removeCallbacks(returnHome);
        if (delay == 0 && next > 0) {
            registerReceiver(receiver, new IntentFilter(Intent.ACTION_CLOSE_SYSTEM_DIALOGS));
        } else if (delay > 0 && next == 0) {
            unregisterReceiver(receiver);
        }
        delay = next;
    }

    @Override protected void onDestroy() {
        if (progress != null) progress.dismiss();
        handler.removeCallbacks(returnHome);
        if (delay > 0) unregisterReceiver(receiver);
        super.onDestroy();
    }

    private LinearLayout column() {
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setClipChildren(false);
        return column;
    }

    private LinearLayout row(LinearLayout parent) {
        LinearLayout row = new LinearLayout(this);
        row.setClipChildren(false);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 5);
        params.topMargin = px(20);
        parent.addView(row, params);
        return row;
    }

    private TextView label(String value) {
        return text(value, 29, "sans-serif-medium");
    }

    private TextView text(String value, int size, String family) {
        TextView view = new TextView(this);
        view.setDuplicateParentStateEnabled(true);
        view.setText(value);
        view.setTextSize(TypedValue.COMPLEX_UNIT_PX, size * unit);
        view.setTextColor(focusColors(LIGHT, INK));
        view.setTypeface(Typeface.create(family, Typeface.NORMAL));
        return view;
    }

    private ImageView image(String name, int normal, int focused) {
        ImageView view = new ImageView(this);
        view.setDuplicateParentStateEnabled(true);
        view.setImageResource(getResources().getIdentifier(name, "drawable", getPackageName()));
        view.setImageTintList(focusColors(normal, focused));
        return view;
    }

    private static ColorStateList focusColors(int normal, int focused) {
        return new ColorStateList(
            new int[][]{{android.R.attr.state_focused}, {android.R.attr.state_pressed}, {}},
            new int[]{focused, focused, normal});
    }

    private Drawable background(int fill, int radius) {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed}, slab(YELLOW, radius));
        states.addState(new int[]{android.R.attr.state_focused}, slab(LIGHT, radius));
        states.addState(new int[]{}, slab(fill, radius));
        return states;
    }

    private GradientDrawable slab(int fill, int radius) {
        GradientDrawable slab = new GradientDrawable();
        slab.setColor(fill);
        slab.setCornerRadius(px(radius));
        return slab;
    }

    private int px(int size) {
        return Math.round(size * unit);
    }
}
