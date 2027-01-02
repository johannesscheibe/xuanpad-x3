package de.lokal.plus;

import android.content.SharedPreferences;

final class StudioSettings implements StudioControls.Backup {
    private static final String PENDING = "preview";
    private final SharedPreferences prefs;

    StudioSettings(SharedPreferences prefs) { this.prefs = prefs; }

    boolean pending() { return prefs.contains(PENDING); }
    @Override public int[] load() { return load(PENDING); }
    @Override public boolean save(int[] values) { return save(PENDING, values); }
    @Override public boolean clear() { return prefs.edit().remove(PENDING).commit(); }

    int[] load(String key) {
        if (!prefs.contains(key)) return null;
        int[] values = StudioControls.UNKNOWN.clone();
        for (int i = 0; i < values.length; i++) values[i] = prefs.getInt(key + i, -1);
        return values;
    }

    boolean save(String key, int[] values) {
        SharedPreferences.Editor edit = prefs.edit().putBoolean(key, true);
        for (int i = 0; i < values.length; i++) edit.putInt(key + i, values[i]);
        return edit.commit();
    }
}
