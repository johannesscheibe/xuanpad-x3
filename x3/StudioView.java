package de.lokal.plus;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.function.BiConsumer;
import java.util.function.IntConsumer;

final class StudioView extends FrameLayout {
    private static final int PICTURE_MODE = 0;
    private static final int COLOR_TEMPERATURE = 5;
    private static final int VOLUME = 6;
    private static final int UNAVAILABLE = -1;
    private static final int FIRST_BUTTON = 7;

    private static final int INK = Color.parseColor("#06182B");
    private static final int LIGHT = Color.parseColor("#F8FCFF");
    private static final int YELLOW = Color.parseColor("#FFDB66");
    private static final int BLUE = Color.parseColor("#1F62B0");
    private static final int BLUE_SOFT = Color.parseColor("#2A5590");
    private static final int BLUE_GLOW = Color.parseColor("#A9D3FF");
    private static final int TEAL = Color.parseColor("#0C7A72");
    private static final int TEAL_SOFT = Color.parseColor("#13665F");
    private static final int TEAL_GLOW = Color.parseColor("#9CEBDA");

    private static final String[] LABELS = {
        "Bildmodus", "Schärfe", "Sättigung", "Helligkeit", "Kontrast", "Farbtemperatur", "Lautstärke"
    };
    private static final String[] HINTS = {
        "Ein Moduswechsel kann mehrere Bildwerte ändern.",
        "An feinen Kanten sollten keine hellen Ränder entstehen.",
        "Achte auf natürliche Hauttöne und kräftige Farben.",
        "Prüfe, ob in dunklen Szenen noch Details sichtbar sind.",
        "Helle Flächen sollten noch feine Abstufungen zeigen.",
        "Die Graustufen sollen weder bläulich noch gelblich wirken.",
        "OK schaltet den Ton aus oder wieder ein."
    };
    private static final String[] BUTTONS = {
        "Behalten", "Zurücksetzen", "Profil speichern", "Profil laden", "Originalmenü"
    };
    private static final String[] BUTTON_HINTS = {
        "Behält die aktuellen Werte.",
        "Stellt die Werte vor der ersten Änderung dieser Vorschau wieder her.",
        "Speichert die aktuellen Werte als Profil.",
        "Lädt die Werte aus dem gespeicherten Profil.",
        "Öffnet das Originalmenü des Projektors."
    };

    private final float unit;
    private final IntConsumer click;
    private final BiConsumer<Integer, Integer> adjust;
    private final Row[] rows = new Row[LABELS.length];
    private final View[] buttons = new View[BUTTONS.length];
    private final TextView hint;
    private final TextView status;
    private boolean busy;
    private final boolean video;
    View previewSlot;

    StudioView(Activity activity, boolean video, IntConsumer click, BiConsumer<Integer, Integer> adjust) {
        super(activity);
        this.video = video;
        this.click = click;
        this.adjust = adjust;
        DisplayMetrics screen = getResources().getDisplayMetrics();
        unit = Math.min(screen.widthPixels / 1280f, screen.heightPixels / 720f);
        setBackgroundColor(INK);
        setClipChildren(false);

        hint = text("", 25, "sans-serif-medium", LIGHT, LIGHT);
        hint.setMaxLines(2);
        status = text("", 23, "sans-serif-medium", YELLOW, YELLOW);
        status.setMaxLines(2);
        status.setEllipsize(TextUtils.TruncateAt.END);
        status.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);

        LinearLayout stage = linear(LinearLayout.VERTICAL);
        stage.setClipToPadding(false);
        stage.setPadding(px(40), px(24), px(40), px(32));
        stage.addView(header(), new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, px(60)));
        LinearLayout.LayoutParams editorParams = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1);
        editorParams.topMargin = px(12);
        stage.addView(editor(), editorParams);
        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, px(68));
        buttonParams.topMargin = px(20);
        stage.addView(buttonRow(), buttonParams);
        addView(stage, new LayoutParams(px(1280), px(720), Gravity.CENTER));
        connectFocus();
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        post(() -> {
            if (findFocus() == null) rows[0].requestFocusFromTouch();
        });
    }

    void render(int[] values, int maxVolume, boolean busy, String message) {
        this.busy = busy;
        for (int i = 0; i < rows.length; i++) {
            rows[i].show(values[i], i == VOLUME ? maxVolume : 100);
        }
        boolean empty = message == null || message.isEmpty();
        status.setText(!empty ? message : busy ? "Wird angewendet …" : "");
    }

    private View header() {
        LinearLayout header = linear(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = text("Bild und Ton", 44, "sans-serif-black", LIGHT, LIGHT);
        title.setIncludeFontPadding(false);
        header.addView(title, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        header.addView(text("Mit links und rechts ändern", 25, "sans-serif-medium",
            BLUE_GLOW, BLUE_GLOW));
        return header;
    }

    private View editor() {
        LinearLayout controls = linear(LinearLayout.VERTICAL);
        for (int i = 0; i < rows.length; i++) {
            rows[i] = new Row(getContext(), i);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1);
            if (i > 0) params.topMargin = px(8);
            controls.addView(rows[i], params);
        }

        LinearLayout preview = linear(LinearLayout.VERTICAL);
        TestPattern pattern = new TestPattern(getContext());
        previewSlot = pattern;
        pattern.setContentDescription("Testbild");
        preview.addView(pattern, new LinearLayout.LayoutParams(px(640), px(360)));
        LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1);
        hintParams.topMargin = px(10);
        preview.addView(hint, hintParams);
        preview.addView(status, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, px(60)));

        LinearLayout editor = linear(LinearLayout.HORIZONTAL);
        editor.addView(controls, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.MATCH_PARENT, 1));
        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(
            px(640), LinearLayout.LayoutParams.MATCH_PARENT);
        previewParams.leftMargin = px(28);
        editor.addView(preview, previewParams);
        return editor;
    }

    private View buttonRow() {
        LinearLayout row = linear(LinearLayout.HORIZONTAL);
        for (int i = 0; i < buttons.length; i++) {
            int index = FIRST_BUTTON + i;
            TextView button = text(BUTTONS[i], 26, "sans-serif-medium", LIGHT, INK);
            button.setGravity(Gravity.CENTER);
            button.setSingleLine();
            entry(button, BUTTON_HINTS[i], i == 0 ? BLUE : BLUE_SOFT, 1.05f);
            button.setOnClickListener(view -> {
                if (!busy) click.accept(index);
            });
            buttons[i] = button;
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT, 1);
            if (i > 0) params.leftMargin = px(12);
            row.addView(button, params);
        }
        return row;
    }

    private void connectFocus() {
        int lastRow = rows.length - 1;
        int lastButton = buttons.length - 1;
        for (int i = 0; i <= lastRow; i++) {
            rows[i].setNextFocusUpId(i == 0 ? buttons[0].getId() : rows[i - 1].getId());
            rows[i].setNextFocusDownId(i == lastRow ? buttons[0].getId() : rows[i + 1].getId());
        }
        for (int i = 0; i <= lastButton; i++) {
            buttons[i].setNextFocusUpId(rows[lastRow].getId());
            buttons[i].setNextFocusDownId(rows[0].getId());
            buttons[i].setNextFocusLeftId(buttons[i == 0 ? lastButton : i - 1].getId());
            buttons[i].setNextFocusRightId(buttons[i == lastButton ? 0 : i + 1].getId());
        }
    }

    private void entry(View view, String description, int fill, float focusedScale) {
        view.setId(View.generateViewId());
        view.setBackground(background(fill));
        view.setFocusable(true);
        view.setOnFocusChangeListener((target, focused) -> {
            if (focused) hint.setText(description);
            float scale = focused ? focusedScale : 1;
            target.animate().scaleX(scale).scaleY(scale).setDuration(120);
        });
    }

    private LinearLayout linear(int orientation) {
        LinearLayout layout = new LinearLayout(getContext());
        layout.setOrientation(orientation);
        layout.setClipChildren(false);
        return layout;
    }

    private TextView text(String value, int size, String family, int normal, int focused) {
        TextView view = new TextView(getContext());
        view.setText(value);
        view.setTextSize(TypedValue.COMPLEX_UNIT_PX, size * unit);
        view.setTextColor(focusColors(normal, focused));
        view.setTypeface(Typeface.create(family, Typeface.NORMAL));
        return view;
    }

    private static ColorStateList focusColors(int normal, int focused) {
        return new ColorStateList(
            new int[][]{{android.R.attr.state_focused}, {android.R.attr.state_pressed}, {}},
            new int[]{focused, focused, normal});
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
        slab.setCornerRadius(px(16));
        return slab;
    }

    private int px(int size) {
        return Math.round(size * unit);
    }

    private final class Row extends LinearLayout {
        private final int index;
        private final boolean choice;
        private final TextView left;
        private final TextView right;
        private final TextView centered;
        private final TextView number;
        private final Track track;
        private int value = UNAVAILABLE;
        private int max = 100;

        Row(Context context, int index) {
            super(context);
            this.index = index;
            choice = index == PICTURE_MODE || index == COLOR_TEMPERATURE;
            boolean sound = index == VOLUME;
            int glow = sound ? BLUE_GLOW : TEAL_GLOW;
            int accent = sound ? BLUE : TEAL;
            setGravity(Gravity.CENTER_VERTICAL);
            setPadding(px(20), 0, px(12), 0);

            addView(child(LABELS[index], LIGHT, INK), new LayoutParams(
                px(196), LayoutParams.WRAP_CONTENT));
            left = child("‹", glow, accent);
            addView(left, new LayoutParams(px(30), LayoutParams.WRAP_CONTENT));

            track = new Track(context, glow, accent);
            centered = child("", LIGHT, INK);
            FrameLayout middle = new FrameLayout(context);
            middle.setDuplicateParentStateEnabled(true);
            middle.addView(track, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, px(12), Gravity.CENTER));
            middle.addView(centered, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER));
            addView(middle, new LayoutParams(0, LayoutParams.MATCH_PARENT, 1));

            number = child("", LIGHT, INK);
            addView(number, new LayoutParams(px(60), LayoutParams.WRAP_CONTENT));
            right = child("›", glow, accent);
            addView(right, new LayoutParams(px(30), LayoutParams.WRAP_CONTENT));
            left.setTextSize(TypedValue.COMPLEX_UNIT_PX, 34 * unit);
            right.setTextSize(TypedValue.COMPLEX_UNIT_PX, 34 * unit);
            ((TextView) getChildAt(0)).setGravity(Gravity.START);

            entry(this, video || sound ? HINTS[index] : "Bildwirkung im USB-Video prüfen. Dort ↑ drücken.",
                sound ? BLUE_SOFT : TEAL_SOFT, 1.02f);
            show(UNAVAILABLE, max);
        }

        private TextView child(String value, int normal, int focused) {
            TextView view = text(value, 26, "sans-serif-medium", normal, focused);
            view.setDuplicateParentStateEnabled(true);
            view.setGravity(Gravity.CENTER);
            view.setSingleLine();
            return view;
        }

        void show(int value, int max) {
            this.value = value;
            this.max = max;
            boolean available = value != UNAVAILABLE;
            boolean ranged = available && !choice;
            String shown = !available ? "Nicht verfügbar"
                : index == PICTURE_MODE ? "Modus " + value
                : index == COLOR_TEMPERATURE ? "Stufe " + value
                : String.valueOf(value);
            centered.setText(shown);
            number.setText(shown);
            centered.setVisibility(ranged ? GONE : VISIBLE);
            track.setVisibility(ranged ? VISIBLE : GONE);
            number.setVisibility(ranged ? VISIBLE : GONE);
            track.setFraction(max > 0 ? Math.max(0, Math.min(1, value / (float) max)) : 0);
            left.setVisibility(available ? VISIBLE : INVISIBLE);
            right.setVisibility(available ? VISIBLE : INVISIBLE);
            left.setAlpha(canMove(-1) ? 1 : 0.3f);
            right.setAlpha(canMove(1) ? 1 : 0.3f);
            getChildAt(0).setAlpha(available ? 1 : 0.6f);
            centered.setAlpha(available ? 1 : 0.6f);
            setContentDescription(LABELS[index] + ", " + shown);
        }

        private boolean canMove(int direction) {
            if (value == UNAVAILABLE) return false;
            return choice || (direction < 0 ? value > 0 : value < max);
        }

        @Override public boolean onKeyDown(int key, KeyEvent event) {
            if (index == StudioControls.VOLUME && (key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER)) {
                if (!busy && event.getRepeatCount() == 0) click.accept(index);
                return true;
            }
            if (key != KeyEvent.KEYCODE_DPAD_LEFT && key != KeyEvent.KEYCODE_DPAD_RIGHT) {
                return super.onKeyDown(key, event);
            }
            int direction = key == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 1;
            if (!busy && (!choice || event.getRepeatCount() == 0) && canMove(direction))
                adjust.accept(index, direction);
            return true;
        }
    }

    private static final class Track extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final ColorStateList colors;
        private float fraction;

        Track(Context context, int normal, int focused) {
            super(context);
            colors = focusColors(normal, focused);
            setDuplicateParentStateEnabled(true);
        }

        void setFraction(float fraction) {
            this.fraction = fraction;
            invalidate();
        }

        @Override protected void drawableStateChanged() {
            super.drawableStateChanged();
            invalidate();
        }

        @Override protected void onDraw(Canvas canvas) {
            float height = getHeight();
            float radius = height / 2;
            paint.setColor(colors.getColorForState(getDrawableState(), colors.getDefaultColor()));
            paint.setAlpha(70);
            canvas.drawRoundRect(0, 0, getWidth(), height, radius, radius, paint);
            if (fraction == 0) return;
            paint.setAlpha(255);
            float end = height + (getWidth() - height) * fraction;
            canvas.drawRoundRect(0, 0, end, height, radius, radius, paint);
        }
    }

    private static final class TestPattern extends View {
        private static final int[] BARS = {
            0xFFC0C0C0, 0xFFC0C000, 0xFF00C0C0, 0xFF00C000, 0xFFC000C0, 0xFFC00000, 0xFF0000C0
        };
        private static final int[] NATURAL = {
            0xFFF1CDB5, 0xFFD9A07A, 0xFFA66E4A, 0xFF6B432C, 0xFF6FA8D6, 0xFF5E8C3A, 0xFFC8553D
        };
        private static final int[] SHADOWS = {8, 16, 24, 36};
        private static final int[] HIGHLIGHTS = {247, 239, 231, 219};
        private static final int RAMP_STEPS = 11;
        private static final int STAR_WEDGES = 36;

        private final Paint paint = new Paint();

        TestPattern(Context context) {
            super(context);
        }

        @Override protected void onDraw(Canvas canvas) {
            float scale = getWidth() / 640f;
            canvas.save();
            canvas.scale(scale, scale);
            rect(canvas, 0, 0, 640, 360, gray(48));
            swatches(canvas, BARS, 16, 100);
            swatches(canvas, NATURAL, 116, 40);
            for (int i = 0; i < RAMP_STEPS; i++) {
                float width = 608f / RAMP_STEPS;
                rect(canvas, 16 + i * width, 168, width, 48,
                    gray(Math.round(255f * i / (RAMP_STEPS - 1))));
            }
            patches(canvas, 16, 0, SHADOWS);
            patches(canvas, 434, 255, HIGHLIGHTS);
            rect(canvas, 218, 228, 204, 116, gray(128));
            star(canvas, 276, 286, 48);
            canvas.restore();
            lines(canvas, scale);
        }

        private void swatches(Canvas canvas, int[] colors, float top, float height) {
            float width = 608f / colors.length;
            for (int i = 0; i < colors.length; i++) {
                rect(canvas, 16 + i * width, top, width, height, colors[i]);
            }
        }

        private void patches(Canvas canvas, float left, int base, int[] levels) {
            rect(canvas, left, 228, 190, 116, gray(base));
            for (int i = 0; i < levels.length; i++) {
                rect(canvas, left + 15 + i * 42, 250, 34, 72, gray(levels[i]));
            }
        }

        private void star(Canvas canvas, float x, float y, float radius) {
            paint.setAntiAlias(true);
            paint.setColor(Color.WHITE);
            canvas.drawCircle(x, y, radius, paint);
            paint.setColor(Color.BLACK);
            float sweep = 360f / STAR_WEDGES / 2;
            for (int i = 0; i < STAR_WEDGES; i++) {
                canvas.drawArc(x - radius, y - radius, x + radius, y + radius,
                    i * sweep * 2, sweep, true, paint);
            }
        }

        // Whole device pixels keep the one-pixel lines crisp at every screen scale.
        private void lines(Canvas canvas, float scale) {
            int left = Math.round(338 * scale);
            int size = Math.round(32 * scale);
            for (int thickness = 1; thickness <= 3; thickness++) {
                int top = Math.round((238 + (thickness - 1) * 33) * scale);
                int bottom = top + Math.round(28 * scale);
                int second = left + Math.round(38 * scale);
                rect(canvas, left, top, size, bottom - top, Color.WHITE);
                rect(canvas, second, top, size, bottom - top, Color.WHITE);
                for (int x = left; x + thickness <= left + size; x += thickness * 2) {
                    rect(canvas, x, top, thickness, bottom - top, Color.BLACK);
                }
                for (int y = top; y + thickness <= bottom; y += thickness * 2) {
                    rect(canvas, second, y, size, thickness, Color.BLACK);
                }
            }
        }

        private void rect(Canvas canvas, float left, float top, float width, float height, int color) {
            paint.setAntiAlias(false);
            paint.setColor(color);
            canvas.drawRect(left, top, left + width, top + height, paint);
        }

        private static int gray(int level) {
            return Color.rgb(level, level, level);
        }
    }
}
