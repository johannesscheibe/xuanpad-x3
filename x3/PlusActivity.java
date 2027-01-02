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
    private static final int BLUE_GLOW = Color.parseColor("#A9D3FF");
    private static final int TEAL = Color.parseColor("#0C7A72");
    private static final int TEAL_GLOW = Color.parseColor("#9CEBDA");
    private static final int PANEL = Color.parseColor("#16395A");
    private static final int MUTED = Color.parseColor("#B4CADF");

    private float unit;
    private int selected;
    private int entryCount;
    private LinearLayout home;
    private LinearLayout extras;
    private TextView heading;
    private View hints;
    private TextView okHint;
    private View holdKey;
    private TextView holdHint;
    private View backHint;
    private TextView message;
    private TextView homeKeyState;
    private AlertDialog activeDialog;
    private HdmiScreen hdmiScreen;
    private View usbEntry;
    private View extrasEntry;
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

        home = homePage();
        extras = extrasPage();
        FrameLayout pages = new FrameLayout(this);
        pages.setClipChildren(false);
        pages.addView(home);
        pages.addView(extras);

        LinearLayout root = column();
        root.setClipToPadding(false);
        root.setPadding(px(48), px(32), px(48), px(28));
        root.addView(header(), new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, px(56)));
        LinearLayout.LayoutParams pagesParams = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1);
        pagesParams.setMargins(0, px(20), 0, px(20));
        root.addView(pages, pagesParams);
        root.addView(footer(), new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, px(60)));
        setContentView(root);

        setDelay(getPreferences(MODE_PRIVATE).getInt("delay", isPreview() ? 0 : 100));
        selected = state == null ? usbEntry.getId() : state.getInt(SELECTED);
    }

    private LinearLayout homePage() {
        LinearLayout page = column();
        LinearLayout sources = row(page, 5);
        usbEntry = source(sources, "USB", "USB-Medien", "Videos ansehen", "Dateien und APKs",
            image("usb", BLUE_GLOW, BLUE),
            new FrameLayout.LayoutParams(px(340), px(280), Gravity.END | Gravity.BOTTOM),
            BLUE, () -> startActivity(new Intent(this, UsbActivity.class)));
        usbEntry.setOnLongClickListener(view -> {
            openApp("com.hisilicon.explorer");
            return true;
        });
        FrameLayout.LayoutParams portParams = new FrameLayout.LayoutParams(
            px(300), px(150), Gravity.END | Gravity.TOP);
        portParams.setMargins(0, px(28), px(28), 0);
        View hdmi = source(sources, "HDMI", "HDMI und Quellen", "HDMI öffnen · ↑ für Bild und Ton", "Quelle wählen",
            image("hdmi", TEAL_GLOW, TEAL), portParams,
            TEAL, () -> {
                hdmiScreen = new HdmiScreen(this);
                hdmiScreen.show();
            });
        hdmi.setOnLongClickListener(view -> {
            launch(new Intent("project.action.source").setPackage("com.smart.mware"), "Nutze die Quellentaste.");
            return true;
        });

        LinearLayout tools = row(page, 3);
        View focus = tool(tools, "Fokus", "Fokus", "Bild scharfstellen", "Projektoreinstellungen",
            "projector", () -> startActivity(new Intent(this, ProjectionActivity.class)));
        focus.setOnLongClickListener(view -> {
            openApp("com.smart.setting");
            return true;
        });
        View keystone = tool(tools, "Trapez", "Trapezkorrektur", "Bildecken ausrichten", "Herstellermenü",
            "keystone", () -> startActivity(new Intent(this, KeystoneActivity.class)));
        keystone.setOnLongClickListener(view -> {
            launch(ProjectionActivity.keystone(), USE_ORIGINAL);
            return true;
        });
        View studio = tool(tools, "Bild + Ton", "Bild und Ton", "Mit Testbild einstellen", "Herstellermenü",
            "picture_mode", () -> startActivity(new Intent(this, StudioActivity.class)));
        studio.setOnLongClickListener(view -> {
            openSetting("project.setting.action.picture_mode");
            return true;
        });
        extrasEntry = tool(tools, "Extras", "Extras", isPreview() ? "Diagnose, Apps und Startverhalten"
                : "Update, Diagnose, Apps und Startverhalten", null,
            "extras", () -> open(updateEntry));

        usbEntry.setNextFocusDownId(focus.getId());
        hdmi.setNextFocusDownId(studio.getId());
        return page;
    }

    private LinearLayout extrasPage() {
        LinearLayout page = column();
        LinearLayout care = row(page, 1);
        if (isPreview()) {
            updateEntry = extra(care, "Beenden", "Vorschau " + UsbUpdate.installed(this, 0).versionName,
                "Vorschau schließen", null, "close", this::finish);
        } else {
            updateEntry = extra(care, "Update",
                "Version " + UsbUpdate.installed(this, 0).versionName,
                UsbUpdate.FILE_NAME + " vom USB-Stick installieren", null, "update", this::startUpdate);
        }
        extra(care, "Diagnose", "USB, ADB, HDMI und System",
            "Systemdaten lesen und auf USB speichern", null, "diagnostics", this::readDiagnostics);

        LinearLayout start = row(page, 1);
        extra(start, "Start-App", "Erscheint nach dem Einschalten",
            "Start-App festlegen", null, "start_app",
            () -> openSetting("com.smart.setting.ejian.BootStartActivity"));
        homeKeyState = text("", 24, "sans-serif");
        extra(start, "Home-Taste", homeKeyState,
            "Rückkehr zu X3 einstellen", null, "home", this::showHomeSettings);

        LinearLayout system = row(page, 1);
        View apps = extra(system, "Apps", "Installierte Apps verwalten",
            "App-Liste öffnen", "Herstellerdienste", "apps",
            () -> launch(new Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS), USE_ORIGINAL));
        apps.setOnLongClickListener(view -> {
            showVendorApps();
            return true;
        });
        extra(system, "Original", "Startmenü des Herstellers",
            "Originalmenü öffnen", null, "original",
            () -> launch(new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .setClassName("com.launcher", "com.launcher.MainActivity")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                "Stelle Home-Taste auf Aus und drücke Home."));
        return page;
    }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        View entry = findViewById(selected);
        open(entry == null ? usbEntry : entry);
    }

    private void open(View entry) {
        boolean inExtras = extras.findViewById(entry.getId()) != null;
        LinearLayout shown = inExtras ? extras : home;
        LinearLayout hidden = inExtras ? home : extras;
        heading.setText(inExtras ? "Extras" : isPreview() ? "X3 Vorschau" : "X3 Plus");
        backHint.setVisibility(inExtras ? View.VISIBLE : View.GONE);
        // Focus moves first. Android refocuses the first visible entry when a focused page disappears.
        shown.setVisibility(View.VISIBLE);
        entry.requestFocusFromTouch();
        hidden.setVisibility(View.GONE);
    }

    @Override public void onBackPressed() {
        if (extras.getVisibility() == View.VISIBLE) open(extrasEntry);
        else if (delay > 0) {
            activeDialog = new AlertDialog.Builder(this).setTitle("X3 beenden?")
                .setMessage("Die Home-Taste öffnet dann das Originalmenü, bis du X3 erneut startest.")
                .setNegativeButton("Bleiben", null)
                .setPositiveButton("Beenden", (dialog, button) -> finish()).show();
        } else super.onBackPressed();
    }

    @Override protected void onPause() {
        resumed = false;
        if (hdmiScreen != null && hdmiScreen.isShowing()) hdmiScreen.dismiss();
        super.onPause();
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (activeDialog != null) activeDialog.dismiss();
        if (hdmiScreen != null && hdmiScreen.isShowing()) hdmiScreen.dismiss();
        if (extras.getVisibility() == View.VISIBLE) open(extrasEntry);
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt(SELECTED, selected);
    }

    private View header() {
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams markParams = new LinearLayout.LayoutParams(px(40), px(40));
        markParams.rightMargin = px(14);
        header.addView(image("mark", LIGHT, LIGHT), markParams);
        heading = text("", 36, "sans-serif-medium");
        header.addView(heading);
        return header;
    }

    private View footer() {
        LinearLayout keys = new LinearLayout(this);
        keys.setGravity(Gravity.CENTER_VERTICAL);
        keys.addView(key("OK"));
        okHint = hint(keys);
        holdKey = key("OK halten");
        keys.addView(holdKey);
        holdHint = hint(keys);
        keys.addView(new View(this), new LinearLayout.LayoutParams(0, 0, 1));
        LinearLayout back = new LinearLayout(this);
        back.setGravity(Gravity.CENTER_VERTICAL);
        back.addView(key("Zurück"));
        hint(back).setText("Startseite");
        keys.addView(back);
        backHint = back;
        hints = keys;

        message = text("", 24, "sans-serif-medium");
        message.setGravity(Gravity.CENTER_VERTICAL);
        message.setMaxLines(2);
        message.setPadding(px(20), 0, px(20), 0);
        message.setVisibility(View.GONE);
        message.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);

        FrameLayout footer = new FrameLayout(this);
        footer.addView(hints);
        footer.addView(message);
        return footer;
    }

    private TextView key(String name) {
        TextView key = text(name, 22, "sans-serif-medium");
        key.setBackground(slab(PANEL, 8));
        key.setPadding(px(12), px(5), px(12), px(5));
        return key;
    }

    private TextView hint(LinearLayout parent) {
        TextView hint = text("", 24, "sans-serif");
        hint.setTextColor(MUTED);
        hint.setSingleLine();
        hint.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(px(12), 0, px(32), 0);
        parent.addView(hint, params);
        return hint;
    }

    private boolean isPreview() {
        return "de.lokal.x3preview".equals(getPackageName());
    }

    private View source(LinearLayout parent, String label, String name, String ok, String hold,
                        ImageView illustration, FrameLayout.LayoutParams illustrationParams,
                        int fill, Runnable action) {
        FrameLayout tile = new FrameLayout(this);
        tile.addView(illustration, illustrationParams);
        TextView title = text(label, 92, "sans-serif-black");
        title.setIncludeFontPadding(false);
        FrameLayout.LayoutParams titleParams = new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.START | Gravity.BOTTOM);
        titleParams.setMargins(px(28), 0, 0, px(14));
        tile.addView(title, titleParams);
        entry(parent, tile, name, ok, hold, fill, 24, 1.02f, action);
        return tile;
    }

    private View tool(LinearLayout parent, String label, String name, String ok, String hold,
                      String icon, Runnable action) {
        FrameLayout tile = new FrameLayout(this);
        tile.setPadding(px(24), px(24), px(24), px(18));
        tile.addView(image(icon, BLUE_GLOW, BLUE), new FrameLayout.LayoutParams(
            px(68), px(68), Gravity.START | Gravity.TOP));
        tile.addView(text(label, 32, "sans-serif-medium"), new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.START | Gravity.BOTTOM));
        entry(parent, tile, name, ok, hold, PANEL, 18, 1.04f, action);
        return tile;
    }

    private View extra(LinearLayout parent, String name, String detail, String ok, String hold,
                       String icon, Runnable action) {
        return extra(parent, name, text(detail, 24, "sans-serif"), ok, hold, icon, action);
    }

    private View extra(LinearLayout parent, String name, TextView detail, String ok, String hold,
                       String icon, Runnable action) {
        LinearLayout tile = new LinearLayout(this);
        tile.setGravity(Gravity.CENTER_VERTICAL);
        tile.setPadding(px(28), 0, px(24), 0);
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(px(64), px(64));
        iconParams.rightMargin = px(24);
        tile.addView(image(icon, BLUE_GLOW, BLUE), iconParams);
        LinearLayout labels = column();
        labels.setDuplicateParentStateEnabled(true);
        labels.addView(text(name, 32, "sans-serif-medium"));
        detail.setTextColor(focusColors(MUTED, INK));
        detail.setSingleLine();
        labels.addView(detail);
        tile.addView(labels, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        entry(parent, tile, name, ok, hold, PANEL, 18, 1.02f, action);
        return tile;
    }

    private void entry(LinearLayout parent, View tile, String name, String ok, String hold,
                       int fill, int radius, float focusedScale, Runnable action) {
        tile.setId(++entryCount);
        tile.setContentDescription(name);
        tile.setTag(new String[]{ok, hold});
        tile.setBackground(background(fill, radius));
        tile.setFocusableInTouchMode(true);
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
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.MATCH_PARENT, 1);
        if (parent.getChildCount() > 0) params.leftMargin = px(20);
        parent.addView(tile, params);
    }

    private void showHelp() {
        String[] actions = (String[]) findViewById(selected).getTag();
        okHint.setText(actions[0]);
        holdHint.setText(actions[1]);
        int hold = actions[1] == null ? View.GONE : View.VISIBLE;
        holdKey.setVisibility(hold);
        holdHint.setVisibility(hold);
        message.setVisibility(View.GONE);
        hints.setVisibility(View.VISIBLE);
    }

    private void showMessage(String value, int fill, int color) {
        message.setText(value);
        message.setTextColor(color);
        message.setBackground(slab(fill, 12));
        hints.setVisibility(View.GONE);
        message.setVisibility(View.VISIBLE);
    }

    private void showError(String value) {
        showMessage(value, YELLOW, INK);
    }

    private void readDiagnostics() {
        AlertDialog loading = new AlertDialog.Builder(this)
            .setMessage("Lese Systemdaten …").show();
        activeDialog = loading;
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
        activeDialog = new AlertDialog.Builder(this)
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
        activeDialog = new AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("Zurück", (dialog, button) -> showDiagnostics(report))
            .setOnCancelListener(dialog -> showDiagnostics(report))
            .show();
    }

    private void exportDiagnostics(Diagnostics report) {
        AlertDialog saving = new AlertDialog.Builder(this)
            .setMessage("Speichere Bericht …").setCancelable(false).show();
        activeDialog = saving;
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
        showMessage("Prüfe " + UsbUpdate.FILE_NAME + " auf dem Stick …", PANEL, LIGHT);
        new Thread(() -> {
            String error = null;
            try {
                UsbUpdate.prepare(this);
            } catch (UsbUpdate.Rejected e) {
                error = e.getMessage();
            } catch (SecurityException e) {
                error = "Zugriff verweigert. Öffne X3-Plus.apk im USB-Dateimanager.";
            } catch (RuntimeException e) {
                error = "Update konnte nicht geprüft werden. Prüfe den Stick und versuche es erneut.";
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
        activeDialog = new AlertDialog.Builder(this)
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
            showError("Das Menü ist für X3 gesperrt. " + recovery);
        }
    }

    private void showHomeSettings() {
        int checked = delay == 100 ? 0 : delay == 450 ? 1 : 2;
        activeDialog = new AlertDialog.Builder(this)
            .setTitle("Rückkehr zu X3 per Home-Taste")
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
        homeKeyState.setText(delay > 0 ? "Rückkehr nach " + delay + " ms" : "Rückkehr ist aus");
    }

    @Override protected void onDestroy() {
        if (activeDialog != null) activeDialog.dismiss();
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

    private LinearLayout row(LinearLayout parent, int weight) {
        LinearLayout row = new LinearLayout(this);
        row.setClipChildren(false);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, weight);
        if (parent.getChildCount() > 0) params.topMargin = px(20);
        parent.addView(row, params);
        return row;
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
