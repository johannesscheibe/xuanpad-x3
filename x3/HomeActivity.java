package de.lokal.x3home;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.ComponentName;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public class HomeActivity extends Activity {
    private static final String SELECTED = "selected";
    private ComponentName home;
    private String hint = "Links und rechts wählen, OK öffnet, Zurück beendet";
    private static final float UNFOCUSED_SCALE = 0.95f;

    private static final int NIGHT = Color.parseColor("#101B2D");
    private static final int PANEL = Color.parseColor("#1E2E47");
    private static final int PANEL_EDGE = Color.parseColor("#4A6187");
    private static final int TEXT = Color.parseColor("#F2F5FA");
    private static final int MUTED = Color.parseColor("#B9C6D9");
    private static final int AMBER = Color.parseColor("#FFC247");
    private static final int AQUA = Color.parseColor("#7FE0D0");
    private static final int ERROR = Color.parseColor("#FFB4A8");

    private final View[] tiles = new View[2];
    private int selected;
    private float unit;
    private TextView status;
    protected LinearLayout content;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        DisplayMetrics screen = getResources().getDisplayMetrics();
        unit = Math.min(screen.widthPixels / 1280f, screen.heightPixels / 720f);

        LinearLayout root = new LinearLayout(this);
        content = root;
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(NIGHT);
        root.setPadding(px(64), px(44), px(64), px(36));
        if (getPackageName().equals("de.lokal.x3launcher")) {
            home = new ComponentName(this, "de.lokal.x3launcher.Home");
            hint = "Zurück öffnet das Originalmenü. Mit ↓ zur Home-Taste.";
        }
        root.addView(text(getTitle().toString(), 36, ColorStateList.valueOf(TEXT), true));

        LinearLayout row = new LinearLayout(this);
        row.setBaselineAligned(false);
        addTile(row, 0, "USB-Medien", "Dateien vom USB-Stick öffnen",
            "com.hisilicon.explorer", AMBER, usbIcon());
        addTile(row, 1, "Projektoreinstellungen", "Fokus und Trapezkorrektur",
            "com.smart.setting", AQUA, slidersIcon());
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1);
        rowParams.setMargins(0, px(24), 0, px(24));
        root.addView(row, rowParams);

        status = text(hint, 26, ColorStateList.valueOf(MUTED), false);
        status.setMinHeight(px(72));
        status.setGravity(Gravity.CENTER_VERTICAL);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        root.addView(status);
        if (home != null) {
            android.widget.Button toggle = new android.widget.Button(this);
            toggle.setAllCaps(false);
            toggle.setText(toggleLabel());
            toggle.setOnClickListener(v -> {
                boolean enable = !homeEnabled();
                getPackageManager().setComponentEnabledSetting(home,
                    enable ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                           : PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP);
                toggle.setText(toggleLabel());
                status.setTextColor(MUTED);
                status.setText(enable ? "Home drücken und X3 Launcher nur einmal auswählen."
                    : "X3 Launcher ist aus der Home-Auswahl entfernt.");
            });
            root.addView(toggle);
        }
        setContentView(root);
        if (state != null) selected = state.getInt(SELECTED);
    }

    private boolean homeEnabled() {
        return getPackageManager().getComponentEnabledSetting(home)
            == PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
    }

    private String toggleLabel() {
        return homeEnabled() ? "Aus Home-Auswahl entfernen" : "Zur Home-Auswahl hinzufügen";
    }

    @Override public void onBackPressed() {
        if (home == null) {
            super.onBackPressed();
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                .setClassName("com.launcher", "com.launcher.MainActivity")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (ActivityNotFoundException | SecurityException e) {
            showError("Originalmenü nicht erreichbar", "Mit ↓ die Home-Auswahl prüfen.");
        }
    }

    @Override protected void onResume() {
        super.onResume();
        tiles[selected].requestFocusFromTouch();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt(SELECTED, selected);
    }

    private void addTile(LinearLayout row, int index, String title, String description,
                         String packageName, int accent, Bitmap icon) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setPadding(px(40), px(40), px(40), px(36));
        tile.setBackground(tileBackground(accent));
        tile.setScaleX(UNFOCUSED_SCALE);
        tile.setScaleY(UNFOCUSED_SCALE);
        tile.setFocusable(true);
        tile.setOnFocusChangeListener((view, focused) -> {
            if (focused) {
                selected = index;
                status.setText(hint);
                status.setTextColor(MUTED);
            }
            float scale = focused ? 1 : UNFOCUSED_SCALE;
            view.animate().scaleX(scale).scaleY(scale).setDuration(120);
        });
        tile.setOnClickListener(view -> {
            selected = index;
            open(title, packageName);
        });

        ImageView image = new ImageView(this);
        image.setDuplicateParentStateEnabled(true);
        image.setImageBitmap(icon);
        image.setImageTintList(focusColors(NIGHT, accent));
        tile.addView(image, new LinearLayout.LayoutParams(px(120), px(120)));
        tile.addView(new View(this), new LinearLayout.LayoutParams(0, 0, 1));
        tile.addView(text(title, 42, focusColors(NIGHT, TEXT), true));
        tile.addView(text(description, 25, focusColors(NIGHT, MUTED), false));

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.MATCH_PARENT, 1);
        if (index > 0) params.leftMargin = px(24);
        row.addView(tile, params);
        tiles[index] = tile;
    }

    private void open(String title, String packageName) {
        PackageManager packages = getPackageManager();
        try {
            Intent intent = packages.getLaunchIntentForPackage(packageName);
            if (intent == null) intent = packages.getLeanbackLaunchIntentForPackage(packageName);
            if (intent == null) {
                showError(title, missingReason(packageName));
                return;
            }
            startActivity(intent);
            status.setText(hint);
            status.setTextColor(MUTED);
        } catch (ActivityNotFoundException e) {
            showError(title, "Android findet den Startbildschirm der App " + packageName + " nicht.");
        } catch (SecurityException e) {
            showError(title, "Android erlaubt X3 Home nicht, die App " + packageName + " zu öffnen.");
        }
    }

    private String missingReason(String packageName) {
        try {
            boolean enabled = getPackageManager().getApplicationInfo(packageName, 0).enabled;
            return "Die App " + packageName + (enabled
                ? " hat keinen Startbildschirm, den X3 Home öffnen kann."
                : " ist deaktiviert. Aktiviere sie in den Android-Einstellungen.");
        } catch (PackageManager.NameNotFoundException e) {
            return "Die App " + packageName + " ist nicht installiert.";
        }
    }

    private void showError(String title, String reason) {
        status.setText(title + " · " + reason);
        status.setTextColor(ERROR);
    }

    private TextView text(String value, int size, ColorStateList color, boolean strong) {
        TextView view = new TextView(this);
        view.setDuplicateParentStateEnabled(true);
        view.setText(value);
        view.setTextSize(TypedValue.COMPLEX_UNIT_PX, size * unit);
        view.setTextColor(color);
        view.setTypeface(Typeface.create(strong ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        return view;
    }

    private StateListDrawable tileBackground(int accent) {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_focused}, panel(accent, 6, Color.WHITE));
        states.addState(new int[]{android.R.attr.state_pressed}, panel(accent, 6, Color.WHITE));
        states.addState(new int[]{}, panel(PANEL, 2, PANEL_EDGE));
        return states;
    }

    private GradientDrawable panel(int fill, int edgeWidth, int edge) {
        GradientDrawable panel = new GradientDrawable();
        panel.setColor(fill);
        panel.setStroke(px(edgeWidth), edge);
        panel.setCornerRadius(px(14));
        return panel;
    }

    private static ColorStateList focusColors(int focused, int normal) {
        return new ColorStateList(
            new int[][]{{android.R.attr.state_focused}, {android.R.attr.state_pressed}, {}},
            new int[]{focused, focused, normal});
    }

    private Bitmap usbIcon() {
        Bitmap icon = Bitmap.createBitmap(px(120), px(120), Bitmap.Config.ARGB_8888);
        Canvas canvas = iconCanvas(icon);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        canvas.drawRoundRect(0, 28, 84, 92, 12, 12, paint);
        canvas.drawRect(84, 40, 118, 80, paint);
        paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
        canvas.drawRect(98, 48, 108, 56, paint);
        canvas.drawRect(98, 64, 108, 72, paint);
        Path play = new Path();
        play.moveTo(32, 42);
        play.lineTo(60, 60);
        play.lineTo(32, 78);
        play.close();
        canvas.drawPath(play, paint);
        return icon;
    }

    private Bitmap slidersIcon() {
        Bitmap icon = Bitmap.createBitmap(px(120), px(120), Bitmap.Config.ARGB_8888);
        Canvas canvas = iconCanvas(icon);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        int[] knobs = {80, 34, 64};
        for (int i = 0; i < knobs.length; i++) {
            int y = 24 + i * 36;
            canvas.drawRoundRect(0, y - 4, 116, y + 4, 4, 4, paint);
            canvas.drawCircle(knobs[i], y, 14, paint);
        }
        return icon;
    }

    private Canvas iconCanvas(Bitmap icon) {
        Canvas canvas = new Canvas(icon);
        canvas.scale(unit, unit);
        return canvas;
    }

    private int px(int size) {
        return Math.round(size * unit);
    }
}
