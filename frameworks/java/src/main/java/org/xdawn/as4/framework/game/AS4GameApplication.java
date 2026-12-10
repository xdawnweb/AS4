package org.xdawn.as4.framework.game;

public interface AS4GameApplication {
    void initialize();

    void update(double fixedDeltaSeconds);

    void render(double interpolationAlpha);

    void shutdown();
}
