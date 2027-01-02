package de.lokal.plus;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.SurfaceTexture;
import android.media.MediaPlayer;
import android.net.Uri;
import java.io.File;
import android.view.Surface;
import android.view.TextureView;
import java.io.IOException;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.VideoView;
import java.util.Locale;

final class UsbPlayer extends FrameLayout {
    private final StudioView editor;
    private VideoView standard;
    private MediaPlayer video;
    private TextureView texture;
    private boolean released;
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
        if (activity.getIntent().getBooleanExtra("texture", false)) {
            info.setText("Player 2 lädt …");
            texture = new TextureView(activity);
            addView(texture, 0, new LayoutParams(-1, -1, Gravity.CENTER));
            texture.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
                public void onSurfaceTextureAvailable(SurfaceTexture t, int w, int h) {
                    if (released) return;
                    Surface surface = new Surface(t);
                    try {
                        video = new MediaPlayer();
                        video.setSurface(surface);
                        video.setOnErrorListener(UsbPlayer.this::error);
                        video.setOnPreparedListener(UsbPlayer.this::prepared);
                        video.setOnCompletionListener(UsbPlayer.this::completed);
                        video.setOnVideoSizeChangedListener((mp, width, height) -> fit());
                        video.setDataSource(path);
                        video.prepareAsync();
                    } catch (IOException | RuntimeException e) {
                        error(video, 0, 0);
                    } finally {
                        surface.release();
                    }
                }
                public boolean onSurfaceTextureDestroyed(SurfaceTexture t) {
                    stopTexture();
                    return true;
                }
                public void onSurfaceTextureSizeChanged(SurfaceTexture t, int w, int h) {}
                public void onSurfaceTextureUpdated(SurfaceTexture t) {}
            });
        } else {
            standard = new VideoView(activity);
            standard.setFocusable(false);
            addView(standard, 0, new LayoutParams(-1, -1, Gravity.CENTER));
            standard.setOnErrorListener(this::error);
            standard.setOnPreparedListener(this::prepared);
            standard.setOnCompletionListener(this::completed);
            standard.setVideoURI(Uri.fromFile(new File(path)));
        }
    }

    private boolean error(MediaPlayer mp, int what, int extra) {
        if (released) return true;
        setKeepScreenOn(false);
        ready = false;
        removeCallbacks(hide);
        info.setVisibility(VISIBLE);
        info.setText("Videofehler " + what + " / " + extra + "   ·   Zurück zur Datei");
        return true;
    }

    private void startVideo() {
        if (standard != null) standard.start(); else video.start();
        setKeepScreenOn(true);
    }

    private void pausePlayback() {
        setKeepScreenOn(false);
        if (standard != null) standard.pause(); else video.pause();
    }

    private void seekTo(int ms) {
        if (standard != null) standard.seekTo(ms); else video.seekTo(ms);
    }

    private int currentPosition() {
        return standard != null ? standard.getCurrentPosition() : video.getCurrentPosition();
    }

    private int duration() {
        return standard != null ? standard.getDuration() : video.getDuration();
    }

    private void prepared(MediaPlayer mp) {
        if (released || (texture != null && mp != video)) return;
        ready = true;
        fit();
        if (position > 0) seekTo(position);
        if (play && foreground) startVideo();
        showInfo();
    }

    private void completed(MediaPlayer mp) {
        if (released || (texture != null && mp != video)) return;
        setKeepScreenOn(false);
        play = false;
        position = 0;
        seekTo(0);
        showInfo();
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        fit();
    }

    private void fit() {
        if (texture == null || !ready || getWidth() == 0 || getHeight() == 0) return;
        int w = video.getVideoWidth(), h = video.getVideoHeight();
        if (w <= 0 || h <= 0) return;
        float scale = Math.min((float) getWidth() / w, (float) getHeight() / h);
        texture.setLayoutParams(new LayoutParams(Math.round(w * scale), Math.round(h * scale), Gravity.CENTER));
    }

    private void stopTexture() {
        setKeepScreenOn(false);
        ready = false;
        if (video != null) video.release();
        video = null;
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
            position = currentPosition();
            pausePlayback();
        }
    }

    void resumeVideo() {
        foreground = true;
        if (ready && play) startVideo();
    }

    void release() {
        setKeepScreenOn(false);
        removeCallbacks(hide);
        released = true;
        ready = false;
        if (standard != null) standard.stopPlayback();
        else stopTexture();
    }

    boolean handle(KeyEvent event) {
        int key = event.getKeyCode();
        boolean jump = key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT;
        if (!jump && key != KeyEvent.KEYCODE_DPAD_CENTER && key != KeyEvent.KEYCODE_ENTER
                && key != KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE && key != KeyEvent.KEYCODE_MEDIA_PLAY
                && key != KeyEvent.KEYCODE_MEDIA_PAUSE) return false;
        if (!ready || event.getAction() != KeyEvent.ACTION_DOWN || event.getRepeatCount() > 0) return true;
        if (jump) {
            int next = UsbFiles.seek(currentPosition(), duration(), key == KeyEvent.KEYCODE_DPAD_RIGHT);
            if (next < 0) {
                showInfo();
                return true;
            }
            position = next;
            seekTo(position);
        } else {
            play = key == KeyEvent.KEYCODE_MEDIA_PLAY || (key != KeyEvent.KEYCODE_MEDIA_PAUSE && !play);
            if (play) startVideo(); else pausePlayback();
            position = currentPosition();
        }
        showInfo();
        return true;
    }

    private void hideInfo() { info.setVisibility(GONE); }

    private void showInfo() {
        removeCallbacks(hide);
        if (!ready) return;
        if (editing()) { hideInfo(); return; }
        info.setVisibility(VISIBLE);
        int length = duration();
        info.setText((texture == null ? "" : "Player 2   ·   ") + time(position)
                + (length > 0 ? " / " + time(length) : "    Dauer unbekannt")
                + (play ? "    OK Pause" : "    OK Abspielen")
                + (length > 0 ? "    ← 10 s →" : "") + "    ↑ Bild und Ton");
        if (play) postDelayed(hide, 3500);
    }

    private static String time(int ms) {
        int seconds = Math.max(0, ms / 1000);
        return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }
}
