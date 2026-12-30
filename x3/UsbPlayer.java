package de.lokal.plus;

import android.app.Activity;
import android.graphics.Color;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;
import java.util.Locale;

final class UsbPlayer extends FrameLayout {
    private final StudioView editor;
    private final VideoView video;
    private final TextView info;
    private final Runnable hide = () -> hideInfo();
    private boolean ready;
    private boolean foreground;
    private boolean play = true;
    private int position;

    UsbPlayer(Activity activity, String path, StudioView editor) {
        super(activity);
        this.editor = editor;
        setBackgroundColor(Color.BLACK);
        video = new VideoView(activity);
        video.setFocusable(false);
        addView(video, new LayoutParams(-1, -1, Gravity.CENTER));
        info = new TextView(activity);
        info.setTextColor(Color.WHITE);
        info.setBackgroundColor(0xe006182b);
        info.setTextSize(20);
        info.setGravity(Gravity.CENTER);
        info.setPadding(16, 16, 16, 16);
        info.setText("Video wird geladen …");
        addView(info, new LayoutParams(-1, -2, Gravity.BOTTOM));
        editor.setVisibility(INVISIBLE);
        editor.previewSlot.setVisibility(INVISIBLE);
        video.setOnErrorListener((mp, what, extra) -> {
            Toast.makeText(activity, "Video nicht lesbar. Format oder Stick prüfen.", Toast.LENGTH_LONG).show();
            activity.finish();
            return true;
        });
        video.setOnPreparedListener(mp -> {
            ready = true;
            if (position > 0) video.seekTo(position);
            if (play && foreground) video.start();
            showInfo();
        });
        video.setOnCompletionListener(mp -> {
            play = false;
            position = 0;
            video.seekTo(0);
            showInfo();
        });
        video.setVideoPath(path);
    }

    boolean editing() { return editor.getVisibility() == VISIBLE; }

    void setEditing(boolean enabled) {
        editor.setVisibility(enabled ? VISIBLE : INVISIBLE);
        LayoutParams params = new LayoutParams(-1, -1);
        if (enabled) {
            View slot = editor.previewSlot;
            int[] xy = new int[2];
            slot.getLocationInWindow(xy);
            int[] origin = new int[2];
            editor.getLocationInWindow(origin);
            params.leftMargin = xy[0] - origin[0];
            params.topMargin = xy[1] - origin[1];
            params.width = slot.getWidth();
            params.height = slot.getHeight();
            editor.requestFocus();
        }
        setLayoutParams(params);
        showInfo();
    }

    void pauseVideo() {
        foreground = false;
        if (ready) {
            position = video.getCurrentPosition();
            video.pause();
        }
    }

    void resumeVideo() {
        foreground = true;
        if (ready && play) video.start();
    }

    void release() {
        removeCallbacks(hide);
        video.stopPlayback();
    }

    boolean handle(KeyEvent event) {
        int key = event.getKeyCode();
        boolean jump = key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT;
        if (!jump && key != KeyEvent.KEYCODE_DPAD_CENTER && key != KeyEvent.KEYCODE_ENTER
                && key != KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE && key != KeyEvent.KEYCODE_MEDIA_PLAY
                && key != KeyEvent.KEYCODE_MEDIA_PAUSE) return false;
        if (!ready || event.getAction() != KeyEvent.ACTION_DOWN || event.getRepeatCount() > 0) return true;
        if (jump) {
            position = UsbFiles.seek(video.getCurrentPosition(), video.getDuration(), key == KeyEvent.KEYCODE_DPAD_RIGHT);
            video.seekTo(position);
        } else {
            play = key == KeyEvent.KEYCODE_MEDIA_PLAY || (key != KeyEvent.KEYCODE_MEDIA_PAUSE && !play);
            if (play) video.start(); else video.pause();
            position = video.getCurrentPosition();
        }
        showInfo();
        return true;
    }

    private void hideInfo() { info.setVisibility(GONE); }

    private void showInfo() {
        removeCallbacks(hide);
        if (editing()) { hideInfo(); return; }
        info.setVisibility(VISIBLE);
        info.setText(time(position) + " / " + time(video.getDuration())
                + (play ? "    OK Pause" : "    OK Abspielen") + "    ← 10 s →    ↑ Bild und Ton");
        if (play) postDelayed(hide, 3500);
    }

    private static String time(int ms) {
        int seconds = Math.max(0, ms / 1000);
        return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }
}
