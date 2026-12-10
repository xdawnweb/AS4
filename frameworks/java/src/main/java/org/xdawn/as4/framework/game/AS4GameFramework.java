package org.xdawn.as4.framework.game;

import java.util.Objects;
import org.xdawn.as4.game.FixedStepGameLoop;

public final class AS4GameFramework {
    private final AS4GameApplication application;
    private final FixedStepGameLoop gameLoop;
    private State state = State.CREATED;

    public AS4GameFramework(
            AS4GameApplication application,
            double stepSeconds,
            double maxFrameSeconds,
            int maxUpdatesPerFrame
    ) {
        this.application = Objects.requireNonNull(application, "application");
        this.gameLoop = new FixedStepGameLoop(stepSeconds, maxFrameSeconds, maxUpdatesPerFrame);
    }

    public void start() {
        if (state != State.CREATED) {
            throw new IllegalStateException("Game framework can only be started once");
        }
        state = State.STARTING;
        try {
            application.initialize();
        } catch (RuntimeException | Error failure) {
            state = State.FAILED;
            throw failure;
        }
        state = State.RUNNING;
    }

    public FixedStepGameLoop.FrameResult tick(double frameSeconds) {
        requireRunning();
        FixedStepGameLoop.FrameResult result =
                gameLoop.advance(frameSeconds, application::update);
        application.render(result.interpolationAlpha());
        return result;
    }

    public void stop() {
        if (state == State.STOPPED) {
            return;
        }
        if (state != State.RUNNING) {
            throw new IllegalStateException("Game framework must be running before it can stop");
        }
        state = State.STOPPED;
        application.shutdown();
    }

    public State state() {
        return state;
    }

    private void requireRunning() {
        if (state != State.RUNNING) {
            throw new IllegalStateException("Game framework is not running");
        }
    }

    public enum State {
        CREATED,
        STARTING,
        RUNNING,
        FAILED,
        STOPPED
    }
}
