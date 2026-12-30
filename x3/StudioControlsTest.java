package de.lokal.plus;

import java.util.Arrays;

public final class StudioControlsTest {
    private static final class Projector implements StudioControls.Device {
        int[] values = {3, 50, 50, 50, 50, 0, 47};
        int ignored = -1;
        int writes;

        public int read(int i) { return values[i]; }

        public void write(int i, int value) {
            writes++;
            if (i == ignored) return;
            values[i] = value;
            if (i == 0) {
                values[1] = value == 1 ? 75 : 50;
                values[2] = value == 1 ? 60 : 50;
                values[5] = value == 1 ? 1 : 0;
            }
        }
    }

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }

    public static void main(String[] args) {
        Projector device = new Projector();
        StudioControls studio = new StudioControls(device, 50);
        int[] original = studio.read();
        check(studio.next(0, 3, 1) == 1 && studio.next(0, 1, -1) == 3);
        check(studio.next(5, 0, -1) == 1 && studio.next(5, 1, 1) == 0);
        check(studio.next(6, 50, 1) == 50 && studio.next(1, 0, -1) == 0);
        check(!studio.set(0, 2) && !studio.set(1, 101) && !studio.set(6, 51));
        check(device.writes == 0);
        check(studio.set(0, 1));
        check(Arrays.equals(studio.read(), new int[]{1,75,60,50,50,1,47}));
        int[] profile = {3, 56, 55, 45, 50, 1, -1};
        check(studio.set(6, 30) && studio.apply(profile));
        check(Arrays.equals(studio.read(), new int[]{3,56,55,45,50,1,30}));
        check(studio.apply(original) && Arrays.equals(studio.read(), original));
        device.ignored = 1;
        check(!studio.set(1, 51) && !studio.apply(profile));
        device.values[0] = 9;
        check(!StudioControls.completePicture(studio.read()));
        check(!studio.set(0, 1));
        int[] audioOnly = {-1,-1,-1,-1,-1,-1,47};
        check(studio.apply(audioOnly) && device.values[0] == 9);
    }
}
