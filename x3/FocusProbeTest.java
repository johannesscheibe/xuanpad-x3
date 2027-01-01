package de.lokal.plus;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class FocusProbeTest {
    private final List<String> calls = new ArrayList<>();

    public int manualFocus(boolean up, int command) {
        calls.add((up ? "up " : "down ") + command);
        return 0;
    }

    private void expect(String... expected) {
        if (!calls.equals(Arrays.asList(expected))) throw new AssertionError(calls);
        calls.clear();
    }

    public static void main(String[] args) {
        FocusProbeTest device = new FocusProbeTest();
        FocusProbe probe = new FocusProbe(FocusProbeTest.class, device);
        FocusKeys keys = new FocusKeys((up, command) -> {
            try {
                probe.move(up, command);
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        });
        for (boolean up : new boolean[]{true, false}) {
            String direction = up ? "up " : "down ";
            keys.down(up, false);
            device.expect();
            keys.up(up, false);
            device.expect(direction + "2");
            keys.down(up, false);
            keys.down(up, true);
            keys.down(up, true);
            keys.up(up, false);
            device.expect(direction + "-1", direction + "0");
            keys.down(up, false);
            keys.down(up, true);
            keys.cancel();
            keys.down(up, true);
            keys.up(up, false);
            device.expect(direction + "-1", direction + "0");
            keys.down(up, false);
            keys.up(up, true);
            device.expect();
        }
        keys.down(true, false);
        keys.down(true, true);
        keys.down(false, false);
        keys.up(true, false);
        keys.up(false, false);
        device.expect("up -1", "up 0", "down 2");
    }
}
