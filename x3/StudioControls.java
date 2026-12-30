package de.lokal.plus;

final class StudioControls {
    static final String[] FIELDS = {"PictureMode", "Sharpness", "Saturation", "Brightness",
            "Contrast", "ColorTemp"};
    static final int VOLUME = 6;
    static final int[] UNKNOWN = {-1,-1,-1,-1,-1,-1,-1};

    interface Device {
        int read(int index);
        void write(int index, int value);
    }

    private final Device device;
    final int maxVolume;

    StudioControls(Device device, int maxVolume) {
        this.device = device;
        this.maxVolume = maxVolume;
    }

    boolean valid(int i, int v) {
        if (i == 0) return v == 1 || v == 3;
        return v >= 0 && v <= (i == VOLUME ? maxVolume : i == 5 ? 1 : 100);
    }

    int[] read() {
        int[] values = UNKNOWN.clone();
        for (int i = 0; i < values.length; i++) {
            int v = device.read(i);
            if (valid(i, v)) values[i] = v;
        }
        return values;
    }

    int next(int i, int current, int direction) {
        if (!valid(i, current)) return -1;
        if (i == 0) return current == 1 ? 3 : 1;
        if (i == 5) return 1 - current;
        int target = current + Integer.signum(direction);
        return valid(i, target) ? target : current;
    }

    boolean set(int i, int target) {
        if (!valid(i, target)) return false;
        int current = device.read(i);
        if (!valid(i, current)) return false;
        if (current == target) return true;
        device.write(i, target);
        return device.read(i) == target;
    }

    // A mode change can reset the individual controls. Read them again after switching.
    boolean apply(int[] target) {
        for (int i = 0; i < target.length; i++) {
            if (target[i] != -1 && !valid(i, target[i])) return false;
        }
        boolean ok = true;
        for (int i = 0; i < target.length; i++) {
            if (target[i] == -1) continue;
            if (!set(i, target[i])) {
                if (i == 0) return false;
                ok = false;
            }
        }
        int[] after = read();
        for (int i = 0; i < target.length; i++) {
            if (target[i] != -1 && target[i] != after[i]) ok = false;
        }
        return ok;
    }

    static boolean completePicture(int[] values) {
        for (int i = 0; i < VOLUME; i++) if (values[i] < 0) return false;
        return true;
    }
}
