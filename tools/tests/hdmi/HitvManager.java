package com.hisilicon.android.tvapi;

import android.view.SurfaceHolder;
import android.view.Surface;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class HitvManager {
    public static final HitvManager INSTANCE = new HitvManager();
    public static HitvManager getInstance() { return INSTANCE; }
    public HitvManager getSourceManager() { return this; }
    public Picture picture;
    public Picture getPicture() { return picture; }

    public static final class Picture {
        private int mode = 3, sharpness = 45, saturation = 50, brightness = 55, contrast = 60, temp = 0;
        public int getPictureMode() { return mode; }
        public int getSharpness() { return sharpness; }
        public int getSaturation() { return saturation; }
        public int getBrightness() { return brightness; }
        public int getContrast() { return contrast; }
        public int getColorTemp() { return temp; }
        public void setPictureMode(int value) { mode = value; }
        public void setSharpness(int value) { sharpness = value; }
        public void setSaturation(int value) { saturation = value; }
        public void setBrightness(int value) { brightness = value; }
        public void setContrast(int value) { contrast = value; }
        public void setColorTemp(int value) { temp = value; }
    }

    public final List<String> calls = new ArrayList<>();
    public int current = 10;
    public int selection;
    public boolean failRelease;

    public List<Integer> getAvailSourceList() { return Collections.singletonList(10); }
    public int getSelectSourceId() { return current; }
    public int getSignalStatus() { return 0; }
    public int setVideoDisplay(SurfaceHolder holder) { calls.add("bind"); return 0; }
    public int selectSource(int source, int window) {
        calls.add("select " + source + " " + window);
        return selection;
    }
    public int deselectSource(int id, boolean flag) {
        calls.add("deselect " + id + " " + flag);
        if (failRelease) throw new IllegalStateException();
        return 0;
    }
    public int clearVideoDisplay(SurfaceHolder holder) { calls.add("clear"); return 0; }
    public int setVideoDisplay(Surface surface) {
        if (surface == null) throw new AssertionError("Missing surface");
        calls.add("surface");
        return 0;
    }
    public int clearVideoDisplay(Surface surface) { calls.add("clear surface"); return 0; }
}
