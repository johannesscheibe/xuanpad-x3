package de.lokal.plus;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.SurfaceTexture;
import android.media.AudioManager;
import android.net.Uri;
import android.view.KeyEvent;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.VideoView;
import com.hisilicon.android.tvapi.HitvManager;
import java.io.FileOutputStream;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadow.api.Shadow;
import org.robolectric.shadows.ShadowActivity;
import org.robolectric.shadows.ShadowAlertDialog;
import org.robolectric.shadows.ShadowLooper;
import org.robolectric.shadows.ShadowVideoView;
import static android.view.KeyEvent.*;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, qualifiers = "w1280dp-h720dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class RemoteTest {
    private ActivityController<PlusActivity> controller;
    private PlusActivity activity;
    private View root;
    private boolean preview;

    @Before public void launch() {
        controller = Robolectric.buildActivity(PlusActivity.class).setup();
        controller.windowFocusChanged(true);
        activity = controller.get();
        root = activity.findViewById(android.R.id.content);
        preview = activity.getPackageName().equals("de.lokal.x3preview");
        ShadowLooper.idleMainLooper(250, TimeUnit.MILLISECONDS);
    }

    @After public void close() {
        controller.close();
        HitvManager.INSTANCE.picture = null;
    }

    @Test public void remoteReachesBothPages() throws Exception {
        assertEquals("USB-Medien", root.findFocus().getContentDescription());
        capture("home");
        move(View.FOCUS_RIGHT, "HDMI und Quellen");
        move(View.FOCUS_DOWN, "Bild und Ton");
        move(View.FOCUS_RIGHT, "Extras");
        press(KEYCODE_DPAD_CENTER);
        assertEquals(preview ? "Beenden" : "Update", root.findFocus().getContentDescription());
        capture("extras");
        move(View.FOCUS_RIGHT, "Diagnose");
        move(View.FOCUS_DOWN, "Home-Taste");
        move(View.FOCUS_DOWN, "Original");
        move(View.FOCUS_LEFT, "Apps");
        move(View.FOCUS_UP, "Start-App");
        press(KEYCODE_BACK);
        assertEquals("Extras", root.findFocus().getContentDescription());
        move(View.FOCUS_LEFT, "Bild und Ton");
        move(View.FOCUS_LEFT, "Trapezkorrektur");
        move(View.FOCUS_LEFT, "Fokus");
        move(View.FOCUS_UP, "USB-Medien");
    }

    @Test public void backRespectsHomeSetting() {
        press(KEYCODE_BACK);
        if (preview) {
            assertTrue(activity.isFinishing());
        } else {
            AlertDialog question = ShadowAlertDialog.getLatestAlertDialog();
            assertTrue(question.isShowing());
            question.cancel();
            assertFalse(activity.isFinishing());
        }
    }

    @Test public void homeReturnsFromExtras() {
        move(View.FOCUS_RIGHT, "HDMI und Quellen");
        move(View.FOCUS_DOWN, "Bild und Ton");
        move(View.FOCUS_RIGHT, "Extras");
        press(KEYCODE_DPAD_CENTER);
        move(View.FOCUS_RIGHT, "Diagnose");
        move(View.FOCUS_DOWN, "Home-Taste");
        press(KEYCODE_DPAD_CENTER);
        AlertDialog choices = ShadowAlertDialog.getLatestAlertDialog();
        assertTrue(choices.isShowing());
        controller.newIntent(new Intent(activity, PlusActivity.class));
        assertFalse(choices.isShowing());
        assertEquals("Extras", root.findFocus().getContentDescription());
        assertFalse(activity.isFinishing());
    }

    @Test public void homeOnlyReturnsWhenEnabledAndIgnoresOtherSystemDialogs() {
        ShadowActivity launched = Shadow.extract(activity);
        Intent closed = new Intent(Intent.ACTION_CLOSE_SYSTEM_DIALOGS);
        activity.sendBroadcast(closed.putExtra("reason", "recentapps"));
        ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS);
        assertNull(launched.getNextStartedActivity());
        activity.sendBroadcast(closed.putExtra("reason", "homekey"));
        ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS);
        Intent next = launched.getNextStartedActivity();
        if (preview) {
            assertNull(next);
        } else {
            assertNotNull(next);
            assertEquals(activity.getComponentName(), next.getComponent());
        }
    }

    @Test public void usbPreservesFileNameAndScreenState() {
        String path = "/storage/test/Film #1 100%.mp4";
        StudioView editor = new StudioView(activity, true, value -> {}, (i, d) -> {});
        UsbPlayer player = new UsbPlayer(activity, path, editor);
        VideoView video = (VideoView) player.getChildAt(0);
        ShadowVideoView shadow = Shadow.extract(video);
        assertEquals(path, Uri.parse(shadow.getVideoURIString()).getPath());
        player.resumeVideo();
        shadow.getOnPreparedListener().onPrepared(null);
        assertTrue(player.getKeepScreenOn());
        shadow.setDuration(-1);
        video.seekTo(27000);
        player.handle(new KeyEvent(ACTION_DOWN, KEYCODE_DPAD_RIGHT));
        assertEquals(27000, video.getCurrentPosition());
        player.handle(new KeyEvent(ACTION_DOWN, KEYCODE_DPAD_CENTER));
        assertFalse(player.getKeepScreenOn());
        player.handle(new KeyEvent(ACTION_DOWN, KEYCODE_DPAD_CENTER));
        assertTrue(player.getKeepScreenOn());
        player.pauseVideo();
        assertFalse(player.getKeepScreenOn());
        player.resumeVideo();
        assertTrue(player.getKeepScreenOn());
        player.release();
        assertFalse(player.getKeepScreenOn());
    }

    @Test public void savedMuteCanBeUndoneAfterReopeningEditor() throws Exception {
        AudioManager audio = activity.getSystemService(AudioManager.class);
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, 4, 0);
        for (int expected : new int[]{0, 4}) {
            try (ActivityController<StudioActivity> editor = Robolectric.buildActivity(StudioActivity.class).setup()) {
                StudioActivity studio = editor.get();
                View page = studio.findViewById(android.R.id.content);
                await(() -> findLabel(page, "Werte werden geprüft") == null);
                View volume = (View) findLabel(page, "Lautstärke").getParent();
                assertTrue(volume.requestFocusFromTouch());
                studio.dispatchKeyEvent(new KeyEvent(ACTION_DOWN, KEYCODE_DPAD_CENTER));
                studio.dispatchKeyEvent(new KeyEvent(ACTION_UP, KEYCODE_DPAD_CENTER));
                await(() -> findLabel(page, "Werte werden geprüft") == null);
                assertEquals(expected, audio.getStreamVolume(AudioManager.STREAM_MUSIC));
                assertTrue(findLabel(page, "Behalten").performClick());
                await(() -> findLabel(page, "Aktuelle Werte übernommen") != null);
                studio.onBackPressed();
                assertTrue(studio.isFinishing());
            }
        }
    }

    @Test public void loadingProfileKeepsCurrentVolumeAndBackRestoresPicture() throws Exception {
        HitvManager.Picture picture = new HitvManager.Picture();
        HitvManager.INSTANCE.picture = picture;
        AudioManager audio = activity.getSystemService(AudioManager.class);
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, 4, 0);
        try (ActivityController<StudioActivity> editor = Robolectric.buildActivity(StudioActivity.class).setup()) {
            View page = editor.get().findViewById(android.R.id.content);
            await(() -> findLabel(page, "Werte werden geprüft") == null);
            assertTrue(findLabel(page, "Profil speichern").performClick());
            assertTrue(ShadowAlertDialog.getLatestAlertDialog().getListView().performItemClick(null, 0, 0));
            await(() -> findLabel(page, "Profil 1 gespeichert") != null);
        }
        picture.setSaturation(35);
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, 2, 0);
        try (ActivityController<StudioActivity> editor = Robolectric.buildActivity(StudioActivity.class).setup()) {
            View page = editor.get().findViewById(android.R.id.content);
            await(() -> findLabel(page, "Werte werden geprüft") == null);
            assertTrue(findLabel(page, "Profil laden").performClick());
            assertTrue(ShadowAlertDialog.getLatestAlertDialog().getListView().performItemClick(null, 0, 0));
            await(() -> findLabel(page, "als Vorschau geladen") != null);
            assertEquals(50, picture.getSaturation());
            assertEquals(2, audio.getStreamVolume(AudioManager.STREAM_MUSIC));
            editor.get().onBackPressed();
            await(() -> editor.get().isFinishing());
            assertEquals(35, picture.getSaturation());
            assertEquals(2, audio.getStreamVolume(AudioManager.STREAM_MUSIC));
        }
    }

    private static View findLabel(View page, String text) {
        ArrayList<View> matches = new ArrayList<>();
        page.findViewsWithText(matches, text, View.FIND_VIEWS_WITH_TEXT);
        return matches.isEmpty() ? null : matches.get(0);
    }

    @Test public void hdmiBindsTheLiveSurface() throws Exception {
        HitvManager api = HitvManager.INSTANCE;
        api.calls.clear();
        HdmiInput input = new HdmiInput(message -> {}, false);
        SurfaceTexture texture = new SurfaceTexture(0);
        Surface surface = new Surface(texture);
        SurfaceHolder holder = (SurfaceHolder) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{SurfaceHolder.class}, (proxy, method, args) -> {
                    if ("getSurface".equals(method.getName())) return surface;
                    throw new AssertionError(method);
                });
        try {
            input.start(holder);
            input.reconnect();
            input.close();
        } finally {
            input.close();
            surface.release();
            texture.release();
        }
        assertEquals(Arrays.asList("surface", "select 10 0", "clear surface", "surface",
                "deselect 10 false", "clear surface"), api.calls);
    }

    @Test public void closeRestoresVolumeBeforeReleasingHdmi() throws Exception {
        AudioManager audio = activity.getSystemService(AudioManager.class);
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, 4, 0);
        HdmiControls panel = new HdmiControls(activity);
        activity.setContentView(panel);
        assertTrue(panel.handle(KEYCODE_DPAD_UP, 0));
        await(() -> panel.getText().toString().contains("Lautstärke"));
        assertTrue(panel.handle(KEYCODE_DPAD_LEFT, 0));
        await(() -> audio.getStreamVolume(AudioManager.STREAM_MUSIC) == 3);
        int[] atClose = {-1};
        panel.release(() -> atClose[0] = audio.getStreamVolume(AudioManager.STREAM_MUSIC));
        await(() -> atClose[0] != -1);
        assertEquals(4, atClose[0]);
    }

    @Test public void hdmiBackRestoresPictureWithoutUndoingRemoteVolumeChange() throws Exception {
        HitvManager.Picture picture = new HitvManager.Picture();
        HitvManager.INSTANCE.picture = picture;
        AudioManager audio = activity.getSystemService(AudioManager.class);
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, 4, 0);
        HdmiControls panel = new HdmiControls(activity);
        activity.setContentView(panel);
        try {
            for (String name : new String[]{"Lautstärke", "Farbtemperatur", "Kontrast", "Helligkeit", "Sättigung"}) {
                assertTrue(panel.handle(KEYCODE_DPAD_UP, 0));
                await(() -> panel.getText().toString().startsWith(name));
            }
            assertTrue(panel.handle(KEYCODE_DPAD_RIGHT, 0));
            await(() -> panel.getText().toString().contains("51"));
            assertEquals(51, picture.getSaturation());
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, 2, 0);
            assertTrue(panel.handle(KEYCODE_BACK, 0));
            await(() -> panel.getVisibility() == View.GONE);
            assertEquals(50, picture.getSaturation());
            assertEquals(2, audio.getStreamVolume(AudioManager.STREAM_MUSIC));
        } finally {
            panel.release(() -> {});
        }
    }

    @Test public void lostSurfaceLeavesRecoverableSettings() throws Exception {
        AudioManager audio = activity.getSystemService(AudioManager.class);
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, 4, 0);
        HdmiControls panel = new HdmiControls(activity);
        activity.setContentView(panel);
        panel.handle(KEYCODE_DPAD_UP, 0);
        await(() -> panel.getText().toString().contains("Lautstärke"));
        panel.handle(KEYCODE_DPAD_LEFT, 0);
        await(() -> audio.getStreamVolume(AudioManager.STREAM_MUSIC) == 3);
        panel.surfaceLost();
        panel.release(() -> {});
        HdmiControls reopened = new HdmiControls(activity);
        activity.setContentView(reopened);
        reopened.showPending();
        assertEquals(View.VISIBLE, reopened.getVisibility());
        assertEquals(3, audio.getStreamVolume(AudioManager.STREAM_MUSIC));
        reopened.handle(KEYCODE_BACK, 0);
        await(() -> reopened.getVisibility() == View.GONE);
        assertEquals(4, audio.getStreamVolume(AudioManager.STREAM_MUSIC));
        reopened.release(() -> {});
    }

    @Test public void hdmiKeepSurvivesReopening() throws Exception {
        AudioManager audio = activity.getSystemService(AudioManager.class);
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, 4, 0);
        HdmiControls panel = new HdmiControls(activity);
        activity.setContentView(panel);
        panel.handle(KEYCODE_DPAD_UP, 0);
        await(() -> panel.getText().toString().contains("Lautstärke"));
        panel.handle(KEYCODE_DPAD_LEFT, 0);
        panel.handle(KEYCODE_DPAD_CENTER, 0);
        await(() -> panel.getVisibility() == View.GONE);
        panel.release(() -> {});
        HdmiControls reopened = new HdmiControls(activity);
        reopened.showPending();
        assertEquals(View.GONE, reopened.getVisibility());
        assertEquals(3, audio.getStreamVolume(AudioManager.STREAM_MUSIC));
        reopened.release(() -> {});
    }

    private static void await(BooleanSupplier done) throws InterruptedException {
        long start = System.nanoTime();
        while (!done.getAsBoolean()) {
            if (System.nanoTime() - start > TimeUnit.SECONDS.toNanos(5)) fail("UI timeout");
            ShadowLooper.idleMainLooper(16, TimeUnit.MILLISECONDS);
            Thread.sleep(5);
        }
    }

    private void press(int code) {
        activity.dispatchKeyEvent(new KeyEvent(ACTION_DOWN, code));
        activity.dispatchKeyEvent(new KeyEvent(ACTION_UP, code));
        ShadowLooper.idleMainLooper(250, TimeUnit.MILLISECONDS);
    }

    private void move(int direction, String expected) {
        View next = root.findFocus().focusSearch(direction);
        assertNotNull(expected, next);
        assertTrue(next.requestFocusFromTouch());
        ShadowLooper.idleMainLooper(250, TimeUnit.MILLISECONDS);
        assertEquals(expected, root.findFocus().getContentDescription());
        checkLayout(root);
    }

    private void capture(String name) throws Exception {
        checkLayout(root);
        Bitmap bitmap = Bitmap.createBitmap(root.getWidth(), root.getHeight(), Bitmap.Config.ARGB_8888);
        root.getRootView().draw(new Canvas(bitmap));
        String folder = "build/rc-ui/" + (preview ? "preview-" : "plus-");
        try (FileOutputStream stream = new FileOutputStream(folder + name + ".png")) {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream));
        }
    }

    private static void checkLayout(View view) {
        if (!view.isShown()) return;
        if (view instanceof ImageView) assertNotNull(((ImageView) view).getDrawable());
        if (view instanceof TextView) {
            TextView label = (TextView) view;
            String text = label.getText().toString();
            if (!text.isEmpty()) {
                assertTrue(text, label.getWidth() > 0 && label.getHeight() > 0);
                assertEquals(text, 0, label.getLayout().getEllipsisCount(0));
                assertTrue(text, label.getLayout().getLineWidth(0) <= label.getWidth() + 1);
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) checkLayout(group.getChildAt(i));
        }
    }
}
