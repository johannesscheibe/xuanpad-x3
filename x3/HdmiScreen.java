package de.lokal.plus;

import android.app.Activity;
import android.app.Dialog;
import android.view.KeyEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.ViewGroup;
import android.widget.Toast;
import java.util.function.Consumer;

final class HdmiScreen extends Dialog implements SurfaceHolder.Callback {
    private final Consumer<String> log;
    private final SurfaceView screen;
    private final boolean useHolder;
    private final Runnable reconnectOnce = () -> reconnect(false);
    private final Runnable timeout = this::dismiss;
    private HdmiInput input;
    private boolean trial = true;
    private HdmiControls controls;
    private boolean closing;

    HdmiScreen(Activity activity) {
        this(activity, message -> android.util.Log.d("X3-HDMI", message), false);
        trial = false;
        controls = new HdmiControls(getContext());
        addContentView(controls, new android.widget.FrameLayout.LayoutParams(-1, -2, android.view.Gravity.BOTTOM));
    }

    HdmiScreen(Activity activity, Consumer<String> log, boolean useHolder) {
        super(activity, android.R.style.Theme_Material_NoActionBar_Fullscreen);
        this.log = log;
        this.useHolder = useHolder;
        screen = new SurfaceView(activity);
        screen.setKeepScreenOn(true);
        screen.getHolder().addCallback(this);
        setContentView(screen, new ViewGroup.LayoutParams(-1, -1));
    }

    @Override public void surfaceCreated(SurfaceHolder holder) {
        if (closing) return;
        try {
            input = new HdmiInput(log, useHolder);
            input.start(holder);
            if (!trial) {
                controls.showPending();
                screen.postDelayed(reconnectOnce, 800);
                return;
            }
            Toast.makeText(getContext(), "OK bleibt im Bild · Zurück beendet · 20 s Test", Toast.LENGTH_SHORT).show();
            screen.postDelayed(timeout, 20000);
        } catch (IllegalStateException e) {
            failure(e.getMessage());
            screen.post(this::dismiss);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            failure((e.getCause() == null ? e : e.getCause()).getClass().getSimpleName());
            screen.post(this::dismiss);
        }
    }

    private void reconnect(boolean manual) {
        if (input == null) return;
        String status;
        try {
            status = input.reconnect();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            status = "HDMI-Verbindung fehlgeschlagen · " + e.getClass().getSimpleName();
        }
        log.accept(status);
        if (manual) Toast.makeText(getContext(), status, Toast.LENGTH_SHORT).show();
    }

    private void failure(String detail) {
        log.accept("HDMI · " + detail);
        if (!trial) Toast.makeText(getContext(),
                "HDMI-Signal prüfen. OK auf HDMI halten für die Quellenwahl.", Toast.LENGTH_LONG).show();
    }

    @Override public boolean onKeyDown(int code, KeyEvent key) {
        if (!trial && controls.handle(code, key.getRepeatCount())) return true;
        if (code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER) {
            if (key.getRepeatCount() > 0) return true;
            if (!trial) {
                screen.removeCallbacks(reconnectOnce);
                reconnect(true);
                return true;
            }
            screen.removeCallbacks(timeout);
            log.accept("HDMI mit OK bestätigt");
            return true;
        }
        return super.onKeyDown(code, key);
    }

    @Override public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {}

    @Override public void surfaceDestroyed(SurfaceHolder holder) {
        if (controls != null) controls.surfaceLost();
        release();
        if (!closing) screen.post(this::dismiss);
    }

    @Override public void dismiss() {
        if (closing) return;
        closing = true;
        screen.removeCallbacks(reconnectOnce);
        if (controls == null) closeScreen();
        else controls.release(this::closeScreen);
    }

    private void closeScreen() {
        release();
        super.dismiss();
    }

    private void release() {
        screen.removeCallbacks(reconnectOnce);
        screen.removeCallbacks(timeout);
        if (input != null) {
            input.close();
            input = null;
        }
    }
}
