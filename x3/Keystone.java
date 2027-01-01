package de.lokal.plus;

import java.util.Arrays;

final class Keystone {
    static final String[] CORNERS = {"lt", "rt", "lb", "rb"};
    private final int[] points;

    Keystone(String values) {
        String[] parts = values.split("[,;]", -1);
        if (!values.matches("[0-9]{1,4},[0-9]{1,4}(;[0-9]{1,4},[0-9]{1,4}){3}"))
            throw new IllegalArgumentException("Eckwerte unlesbar");
        points = new int[8];
        for (int i = 0; i < 8; i++) points[i] = Integer.parseInt(parts[i]);
        if (!valid()) throw new IllegalArgumentException("Eckwerte außerhalb des Testbereichs");
    }

    private Keystone(int[] points) { this.points = points; }

    private boolean valid() {
        for (int i = 0; i < 4; i++) {
            int dx = i % 2 == 0 ? x(i) : 1280 - x(i);
            int dy = i < 2 ? 720 - y(i) : y(i);
            if (dx < 0 || dy < 0 || dx > 320 || dy > 180) return false;
        }
        return true;
    }

    int x(int i) { return points[i * 2]; }
    int y(int i) { return points[i * 2 + 1]; }
    String pair(int i) { return x(i) + "," + y(i); }
    String encode() { return pair(0) + ";" + pair(1) + ";" + pair(2) + ";" + pair(3); }

    Keystone move(int corner, int dx, int dy, boolean paired) {
        int[] next = Arrays.copyOf(points, 8);
        next[2 * corner] += dx;
        next[2 * corner + 1] += dy;
        if (paired) {
            next[2 * (corner ^ 1)] -= dx;
            next[2 * (corner ^ 2) + 1] -= dy;
        }
        Keystone result = new Keystone(next);
        return result.valid() ? result : this;
    }
}
