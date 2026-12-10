package org.xdawn.as4.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class FixedStepGameLoopTest {
    @Test
    void advancesInDeterministicFixedSteps() {
        var loop = new FixedStepGameLoop(0.1, 0.5, 5);
        var updates = new AtomicInteger();

        var first = loop.advance(0.25, ignored -> updates.incrementAndGet());
        var second = loop.advance(0.05, ignored -> updates.incrementAndGet());

        assertEquals(2, first.updates());
        assertEquals(3, updates.get());
        assertEquals(1, second.updates());
        assertEquals(0, second.interpolationAlpha(), 1e-12);
    }

    @Test
    void dropsExcessiveFrameTimeAndRejectsInvalidDeltas() {
        var loop = new FixedStepGameLoop(0.1, 0.3, 2);
        var result = loop.advance(1, ignored -> {});

        assertEquals(2, result.updates());
        assertEquals(0.7, result.droppedSeconds(), 1e-12);
        assertThrows(IllegalArgumentException.class, () -> loop.advance(-1, ignored -> {}));
    }
}
