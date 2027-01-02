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

    int muteTarget(int current, int lastAudible) {
        if (!valid(VOLUME, current)) return -1;
        if (current > 0) return 0;
        return lastAudible > 0 && valid(VOLUME, lastAudible) ? lastAudible : -1;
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

    boolean apply(int[] target) {
        if (target.length != UNKNOWN.length) return false;
        boolean picture = false;
        for (int i = 0; i < VOLUME; i++) picture |= target[i] != -1;
        if (!picture && target[VOLUME] == -1) return true;
        boolean ok = true;
        if (picture) {
            for (int i = 0; i < VOLUME; i++) ok &= valid(i, target[i]);
            if (ok && set(0, target[0])) {
                for (int i = 1; i < VOLUME; i++) ok &= set(i, target[i]);
            } else {
                ok = false;
            }
        }
        if (target[VOLUME] != -1) ok &= set(VOLUME, target[VOLUME]);
        int[] after = read();
        for (int i = 0; i < target.length; i++) {
            if (target[i] != -1 && target[i] != after[i]) ok = false;
        }
        return ok;
    }

    interface Backup {
        int[] load();
        boolean save(int[] values);
        boolean clear();
    }

    static final class Preview {
        private final StudioControls controls;
        private final Backup backup;

        Preview(StudioControls controls, Backup backup) {
            this.controls = controls;
            this.backup = backup;
        }

        boolean adjust(int index, int direction) {
            int[] current = controls.read();
            int target = controls.next(index, current[index], direction);
            if (target < 0) return false;
            if (target == current[index]) return true;
            return remember(current, index == VOLUME) && controls.set(index, target);
        }

        boolean remember(int[] current, boolean volume) {
            int[] original = backup.load();
            if (original == null) original = UNKNOWN.clone();
            if (volume) {
                if (original[VOLUME] >= 0) return true;
                if (current[VOLUME] < 0) return false;
                original[VOLUME] = current[VOLUME];
            } else {
                if (!completePicture(current)) return false;
                if (completePicture(original)) return true;
                System.arraycopy(current, 0, original, 0, VOLUME);
            }
            return backup.save(original);
        }

        boolean restore() {
            int[] original = backup.load();
            return original == null || (controls.apply(original) && backup.clear());
        }
    }

    static boolean completePicture(int[] values) {
        for (int i = 0; i < VOLUME; i++) if (values[i] < 0) return false;
        return true;
    }
}
