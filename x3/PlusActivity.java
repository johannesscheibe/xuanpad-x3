package de.lokal.plus;

import android.app.Activity;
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
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

public class PlusActivity extends Activity {
    private static final String SELECTED = "selected";
    private static final String USE_ORIGINAL = "Nutze das Originalmenü.";

    private static final int INK = Color.parseColor("#04222A");
    private static final int PANEL = Color.parseColor("#0F4C5A");
    private static final int LIGHT = Color.parseColor("#F7FCFA");
    private static final int MIST = Color.parseColor("#C3DEDF");
    private static final int YELLOW = Color.parseColor("#FFD23F");
    private static final int ERROR = Color.parseColor("#FFB9A8");

    private float unit;
    private int selected;
    private int entryCount;
    private TextView help;
    private LinearLayout homeEntry;
    private TextView homeValue;
    private int delay;
    private final Handler handler = new Handler();
    private final Runnable returnHome = () -> launch("X3 Plus", new Intent(this, PlusActivity.class)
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

        LinearLayout sources = column();
        LinearLayout usb = source(sources, "USB", "Dateien vom Stick",
            "Öffnet Videos und andere Dateien vom USB-Stick.",
            () -> openApp("USB", "com.hisilicon.explorer"));
        gap(sources, 20);
        LinearLayout hdmi = source(sources, "HDMI", "Quelle wählen",
            "Öffnet die Quellenauswahl für angeschlossene Geräte.",
            () -> launch("HDMI", new Intent("project.action.source").setPackage("com.smart.mware"),
                "Nutze die Quellentaste."));

        LinearLayout options = column();
        LinearLayout firstImage = option(options, "Projektoreinstellungen",
            "Öffnet Fokus und Trapezkorrektur.",
            () -> openApp("Projektoreinstellungen", "com.smart.setting"));
        option(options, "Trapezkorrektur", "Richtet ein schräges Bild gerade aus.",
            () -> openSetting("Trapezkorrektur", "project.setting.action.MANUAL_CORRECTION"));
        option(options, "Bildmodus", "Öffnet die Auswahl der Bildmodi.",
            () -> openSetting("Bildmodus", "project.setting.action.picture_mode"));
        gap(options, 20);
        homeEntry = option(options, "Home-Taste", "", this::nextDelay);
        homeValue = text("", 32, YELLOW, "sans-serif-medium");
        homeEntry.addView(homeValue);
        option(options, "Start-App", "Legt fest, welche App nach dem Einschalten erscheint.",
            () -> openSetting("Start-App", "com.smart.setting.ejian.BootStartActivity"));
        option(options, "Apps verwalten", "Zeigt installierte Apps. Dort kannst du sie auch entfernen.",
            () -> launch("Apps verwalten",
                new Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS), USE_ORIGINAL));
        option(options, "Originalmenü", "Öffnet das Menü des Herstellers.",
            () -> launch("Originalmenü", new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .setClassName("com.launcher", "com.launcher.MainActivity")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                "Stelle die Home-Taste auf Aus und drücke Home."));

        usb.setNextFocusRightId(firstImage.getId());
        hdmi.setNextFocusRightId(homeEntry.getId());

        LinearLayout main = new LinearLayout(this);
        main.addView(sources, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.MATCH_PARENT, 5));
        LinearLayout.LayoutParams optionParams = new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.MATCH_PARENT, 6);
        optionParams.leftMargin = px(28);
        main.addView(options, optionParams);

        help = text("", 30, MIST, "sans-serif-medium");
        help.setGravity(Gravity.CENTER_VERTICAL);
        help.setMaxLines(2);
        help.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        LinearLayout.LayoutParams helpParams = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, px(80));
        helpParams.topMargin = px(16);
        helpParams.leftMargin = px(32);

        LinearLayout root = column();
        root.setPadding(px(48), px(40), px(48), px(28));
        root.addView(main, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        root.addView(help, helpParams);
        setContentView(root);

        setDelay(getPreferences(MODE_PRIVATE).getInt("delay", 100));
        selected = state == null ? usb.getId() : state.getInt(SELECTED);
    }

    @Override protected void onResume() {
        super.onResume();
        findViewById(selected).requestFocusFromTouch();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt(SELECTED, selected);
    }

    private LinearLayout source(LinearLayout parent, String name, String detail,
                                String description, Runnable action) {
        LinearLayout tile = entry(parent, PANEL, description, action);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = text(name, 128, LIGHT, "sans-serif-black");
        title.setIncludeFontPadding(false);
        tile.addView(title);
        tile.addView(text(detail, 34, MIST, "sans-serif-medium"));
        return tile;
    }

    private LinearLayout option(LinearLayout parent, String name, String description, Runnable action) {
        LinearLayout row = entry(parent, Color.TRANSPARENT, description, action);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(text(name, 36, LIGHT, "sans-serif-medium"),
            new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        return row;
    }

    private LinearLayout entry(LinearLayout parent, int fill, String description, Runnable action) {
        LinearLayout entry = new LinearLayout(this);
        entry.setId(++entryCount);
        entry.setTag(description);
        entry.setPadding(px(32), 0, px(32), 0);
        entry.setBackground(background(fill));
        entry.setFocusable(true);
        entry.setOnFocusChangeListener((view, focused) -> {
            if (focused) {
                selected = view.getId();
                showHelp();
            }
        });
        entry.setOnClickListener(view -> {
            selected = view.getId();
            action.run();
        });
        parent.addView(entry, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        return entry;
    }

    private void showHelp() {
        help.setTextColor(MIST);
        help.setText((String) findViewById(selected).getTag());
    }

    private void showError(String message) {
        help.setTextColor(ERROR);
        help.setText(message);
    }

    private void openSetting(String name, String action) {
        launch(name, new Intent(action).setPackage("com.smart.setting"), USE_ORIGINAL);
    }

    private void openApp(String name, String packageName) {
        PackageManager packages = getPackageManager();
        Intent intent = packages.getLaunchIntentForPackage(packageName);
        if (intent == null) intent = packages.getLeanbackLaunchIntentForPackage(packageName);
        if (intent == null) {
            showError(missingReason(packageName));
            return;
        }
        launch(name, intent, USE_ORIGINAL);
    }

    private String missingReason(String packageName) {
        try {
            boolean enabled = getPackageManager().getApplicationInfo(packageName, 0).enabled;
            return "Die App " + packageName + (enabled
                ? " hat keinen Startbildschirm."
                : " ist deaktiviert. Aktiviere sie unter Apps verwalten.");
        } catch (PackageManager.NameNotFoundException e) {
            return "Die App " + packageName + " ist nicht installiert.";
        }
    }

    private void launch(String name, Intent intent, String recovery) {
        try {
            startActivity(intent);
            showHelp();
        } catch (ActivityNotFoundException e) {
            showError(name + " fehlt auf diesem Gerät. " + recovery);
        } catch (SecurityException e) {
            showError(name + " ist für X3 Plus gesperrt. " + recovery);
        }
    }

    private void nextDelay() {
        setDelay(delay == 100 ? 450 : delay == 450 ? 0 : 100);
        getPreferences(MODE_PRIVATE).edit().putInt("delay", delay).apply();
        showHelp();
    }

    private void setDelay(int next) {
        handler.removeCallbacks(returnHome);
        if (delay == 0 && next > 0) {
            registerReceiver(receiver, new IntentFilter(Intent.ACTION_CLOSE_SYSTEM_DIALOGS));
        } else if (delay > 0 && next == 0) {
            unregisterReceiver(receiver);
        }
        delay = next;
        homeValue.setText(next == 0 ? "Aus" : next + " ms");
        homeEntry.setTag(next == 0
            ? "Home öffnet das Originalmenü. OK schaltet die Rückkehr zu X3 Plus ein."
            : "Home führt nach " + next + " ms zu X3 Plus zurück. OK wechselt zu "
                + (next == 100 ? "450 ms." : "Aus."));
    }

    @Override protected void onDestroy() {
        handler.removeCallbacks(returnHome);
        if (delay > 0) unregisterReceiver(receiver);
        super.onDestroy();
    }

    private LinearLayout column() {
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        return column;
    }

    private void gap(LinearLayout parent, int height) {
        parent.addView(new View(this), new LinearLayout.LayoutParams(0, px(height)));
    }

    private TextView text(String value, int size, int color, String family) {
        TextView view = new TextView(this);
        view.setDuplicateParentStateEnabled(true);
        view.setText(value);
        view.setTextSize(TypedValue.COMPLEX_UNIT_PX, size * unit);
        view.setTextColor(new ColorStateList(
            new int[][]{{android.R.attr.state_focused}, {android.R.attr.state_pressed}, {}},
            new int[]{INK, INK, color}));
        view.setTypeface(Typeface.create(family, Typeface.NORMAL));
        return view;
    }

    private Drawable background(int fill) {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed}, slab(YELLOW));
        states.addState(new int[]{android.R.attr.state_focused}, slab(LIGHT));
        states.addState(new int[]{}, slab(fill));
        return states;
    }

    private GradientDrawable slab(int fill) {
        GradientDrawable slab = new GradientDrawable();
        slab.setColor(fill);
        slab.setCornerRadius(px(12));
        return slab;
    }

    private int px(int size) {
        return Math.round(size * unit);
    }
}
