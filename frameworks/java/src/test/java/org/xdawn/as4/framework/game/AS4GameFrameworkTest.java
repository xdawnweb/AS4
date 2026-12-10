package org.xdawn.as4.framework.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class AS4GameFrameworkTest {
    @Test
    void ownsApplicationLifecycleAndFixedStepRendering() {
        List<String> events = new ArrayList<>();
        AS4GameApplication application = new AS4GameApplication() {
            @Override
            public void initialize() {
                events.add("initialize");
            }

            @Override
            public void update(double delta) {
                events.add("update:" + delta);
            }

            @Override
            public void render(double alpha) {
                events.add("render:" + alpha);
            }

            @Override
            public void shutdown() {
                events.add("shutdown");
            }
        };
        var framework = new AS4GameFramework(application, 0.1, 0.5, 5);

        assertThrows(IllegalStateException.class, () -> framework.tick(0.1));
        framework.start();
        var frame = framework.tick(0.25);
        framework.stop();
        framework.stop();

        assertEquals(2, frame.updates());
        assertEquals(AS4GameFramework.State.STOPPED, framework.state());
        assertEquals("initialize", events.getFirst());
        assertTrue(events.get(3).startsWith("render:"));
        assertEquals("shutdown", events.getLast());
        assertThrows(IllegalStateException.class, framework::start);
    }

    @Test
    void doesNotHideLifecycleFailures() {
        var framework = new AS4GameFramework(new AS4GameApplication() {
            @Override
            public void initialize() {
                throw new IllegalStateException("initialize failed");
            }

            @Override
            public void update(double delta) {
            }

            @Override
            public void render(double alpha) {
            }

            @Override
            public void shutdown() {
            }
        }, 0.1, 0.5, 5);

        assertThrows(IllegalStateException.class, framework::start);
        assertEquals(AS4GameFramework.State.FAILED, framework.state());
    }
}
