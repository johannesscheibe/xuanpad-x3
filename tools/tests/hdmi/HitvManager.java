package com.hisilicon.android.tvapi;

import android.view.SurfaceHolder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class HitvManager {
    public static final HitvManager INSTANCE = new HitvManager();
    public static HitvManager getInstance() { return INSTANCE; }
    public HitvManager getSourceManager() { return this; }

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
}
