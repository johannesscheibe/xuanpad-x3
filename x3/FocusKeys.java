package de.lokal.plus;

final class FocusKeys {
    interface Motor { void send(boolean up, int command); }

    private final Motor motor;
    private Boolean direction;
    private boolean running;

    FocusKeys(Motor motor) { this.motor = motor; }

    void down(boolean up, boolean repeat) {
        if (!repeat) {
            cancel();
            direction = up;
        } else if (direction != null && direction == up && !running) {
            running = true;
            motor.send(up, -1);
        }
    }

    void up(boolean up, boolean canceled) {
        if (direction == null || direction != up) return;
        if (!running && !canceled) motor.send(up, 2);
        cancel();
    }

    void cancel() {
        if (running) motor.send(direction, 0);
        running = false;
        direction = null;
    }
}
