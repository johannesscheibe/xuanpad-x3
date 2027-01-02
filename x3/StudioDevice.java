package de.lokal.plus;

import android.media.AudioManager;

final class StudioDevice implements StudioControls.Device {
    private final AudioManager audio;
    private Class<?> api;
    private Object picture;
    private volatile boolean disconnected;

    StudioDevice(AudioManager audio) {
        this.audio = audio;
        try {
            Class<?> manager = Class.forName("com.hisilicon.android.tvapi.HitvManager");
            Object tv = manager.getMethod("getInstance").invoke(null);
            api = manager.getMethod("getPicture").getReturnType();
            picture = manager.getMethod("getPicture").invoke(tv);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            picture = null;
        }
    }

    void disconnect() { disconnected = true; }

    @Override public int read(int i) {
        if (disconnected) return -1;
        try {
            if (i == StudioControls.VOLUME) return audio.getStreamVolume(AudioManager.STREAM_MUSIC);
            if (picture == null) return -1;
            return (Integer) api.getMethod("get" + StudioControls.FIELDS[i]).invoke(picture);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            return -1;
        }
    }

    @Override public void write(int i, int value) {
        if (disconnected) return;
        try {
            if (i == StudioControls.VOLUME) audio.setStreamVolume(AudioManager.STREAM_MUSIC, value, 0);
            else api.getMethod("set" + StudioControls.FIELDS[i], int.class).invoke(picture, value);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            // The caller verifies the value even if the vendor implementation throws.
        }
    }
}
