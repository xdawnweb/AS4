package org.xdawn.as4.motion;

import java.util.Objects;

public record Tween(double from, double to, double durationSeconds, Easing easing) {
    public Tween {
        if (!Double.isFinite(from) || !Double.isFinite(to)) {
            throw new IllegalArgumentException("Tween endpoints must be finite");
        }
        if (!Double.isFinite(durationSeconds) || durationSeconds <= 0) {
            throw new IllegalArgumentException("Tween duration must be finite and positive");
        }
        Objects.requireNonNull(easing, "easing");
    }

    public double valueAt(double elapsedSeconds) {
        if (!Double.isFinite(elapsedSeconds)) {
            throw new IllegalArgumentException("Elapsed time must be finite");
        }
        double progress = Math.clamp(elapsedSeconds / durationSeconds, 0, 1);
        return from + (to - from) * easing.apply(progress);
    }
}
