package org.xdawn.as4.game;

import java.util.Objects;
import java.util.function.DoubleConsumer;

public final class FixedStepGameLoop {
    private final double stepSeconds;
    private final double maxFrameSeconds;
    private final int maxUpdatesPerFrame;
    private double accumulator;

    public FixedStepGameLoop(double stepSeconds, double maxFrameSeconds, int maxUpdatesPerFrame) {
        if (!Double.isFinite(stepSeconds) || stepSeconds <= 0) {
            throw new IllegalArgumentException("Step duration must be finite and positive");
        }
        if (!Double.isFinite(maxFrameSeconds) || maxFrameSeconds < stepSeconds) {
            throw new IllegalArgumentException("Maximum frame duration must be finite and at least one step");
        }
        if (maxUpdatesPerFrame <= 0) {
            throw new IllegalArgumentException("Maximum updates per frame must be positive");
        }
        this.stepSeconds = stepSeconds;
        this.maxFrameSeconds = maxFrameSeconds;
        this.maxUpdatesPerFrame = maxUpdatesPerFrame;
    }

    public FrameResult advance(double frameSeconds, DoubleConsumer update) {
        Objects.requireNonNull(update, "update");
        if (!Double.isFinite(frameSeconds) || frameSeconds < 0) {
            throw new IllegalArgumentException("Frame duration must be finite and non-negative");
        }

        double acceptedFrameSeconds = Math.min(frameSeconds, maxFrameSeconds);
        double droppedSeconds = frameSeconds - acceptedFrameSeconds;
        accumulator += acceptedFrameSeconds;
        int updates = 0;
        double stepTolerance = stepSeconds * 1e-12;
        while (accumulator >= stepSeconds - stepTolerance && updates < maxUpdatesPerFrame) {
            update.accept(stepSeconds);
            accumulator -= stepSeconds;
            if (accumulator < 0 && Math.abs(accumulator) <= stepTolerance) {
                accumulator = 0;
            }
            updates++;
        }
        if (accumulator >= stepSeconds) {
            double retained = accumulator % stepSeconds;
            droppedSeconds += accumulator - retained;
            accumulator = retained;
        }
        return new FrameResult(updates, accumulator / stepSeconds, droppedSeconds);
    }

    public record FrameResult(int updates, double interpolationAlpha, double droppedSeconds) {
    }
}
