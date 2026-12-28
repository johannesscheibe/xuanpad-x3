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
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public class PlusActivity extends Activity {
    private static final String SELECTED = "selected";
    private static final String USE_ORIGINAL = "Nutze das Originalmenü.";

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
    private View homeEntry;
    private TextView homeLabel;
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
        View usb = source(device, "USB", "USB-Medien", "Öffnet Videos und andere Dateien vom Stick.",
            image("usb", BLUE_GLOW, BLUE),
            new FrameLayout.LayoutParams(px(340), px(280), Gravity.END | Gravity.BOTTOM),
            BLUE, () -> openApp("com.hisilicon.explorer"));
        LinearLayout deviceRow = row(device);
        homeLabel = label("");
        homeEntry = option(deviceRow, homeLabel, "Home-Taste", "", "home_key",
            BLUE_SOFT, BLUE_GLOW, BLUE, this::nextDelay);
        option(deviceRow, label("Start-App"), "Start-App",
            "Legt fest, welche App nach dem Einschalten erscheint.", "start_app",
            BLUE_SOFT, BLUE_GLOW, BLUE,
            () -> openSetting("com.smart.setting.ejian.BootStartActivity"));
        option(deviceRow, label("Apps"), "Apps verwalten",
            "Zeigt installierte Apps. Dort kannst du sie auch entfernen.", "apps",
            BLUE_SOFT, BLUE_GLOW, BLUE,
            () -> launch(new Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS), USE_ORIGINAL));
        option(deviceRow, label("Original"), "Originalmenü", "Öffnet das Menü des Herstellers.", "original",
            BLUE_SOFT, BLUE_GLOW, BLUE,
            () -> launch(new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .setClassName("com.launcher", "com.launcher.MainActivity")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                "Stelle die Home-Taste auf Aus und drücke Home."));

        LinearLayout picture = column();
        FrameLayout.LayoutParams portParams = new FrameLayout.LayoutParams(
            px(300), px(150), Gravity.END | Gravity.TOP);
        portParams.setMargins(0, px(28), px(28), 0);
        View hdmi = source(picture, "HDMI", "HDMI und Quellen", "Öffnet die Auswahl für angeschlossene Geräte.",
            image("hdmi", TEAL_GLOW, TEAL), portParams,
            TEAL, () -> launch(new Intent("project.action.source").setPackage("com.smart.mware"),
                "Nutze die Quellentaste."));
        LinearLayout pictureRow = row(picture);
        View projector = option(pictureRow, label("Projektor"), "Projektoreinstellungen",
            "Öffnet Fokus und Trapezkorrektur.", "projector",
            TEAL_SOFT, TEAL_GLOW, TEAL, () -> openApp("com.smart.setting"));
        option(pictureRow, label("Trapez"), "Trapezkorrektur",
            "Richtet ein schräges Bild gerade aus.", "keystone",
            TEAL_SOFT, TEAL_GLOW, TEAL,
            () -> openSetting("project.setting.action.MANUAL_CORRECTION"));
        option(pictureRow, label("Bildmodus"), "Bildmodus",
            "Öffnet die Auswahl der Bildmodi.", "picture_mode",
            TEAL_SOFT, TEAL_GLOW, TEAL,
            () -> openSetting("project.setting.action.picture_mode"));

        usb.setNextFocusDownId(homeEntry.getId());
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

    private View header() {
        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        heading = text("", 50, "sans-serif-black");
        heading.setIncludeFontPadding(false);
        titleRow.addView(heading, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        LinearLayout.LayoutParams markParams = new LinearLayout.LayoutParams(px(44), px(44));
        markParams.rightMargin = px(12);
        titleRow.addView(image("mark", LIGHT, LIGHT), markParams);
        titleRow.addView(text("X3 Plus", 32, "sans-serif-medium"));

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
        homeLabel.setText(next == 0 ? "Home aus" : "Home " + next);
        homeEntry.setTag(next == 0
            ? "Öffnet das Originalmenü. OK schaltet die Rückkehr zu X3 Plus ein."
            : "Führt nach " + next + " ms zu X3 Plus zurück. OK wechselt zu "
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
