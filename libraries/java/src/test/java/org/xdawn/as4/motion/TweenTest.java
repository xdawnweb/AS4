package org.xdawn.as4.motion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class TweenTest {
    @Test
    void interpolatesAndClampsElapsedTime() {
        var tween = new Tween(10, 20, 2, Easing.LINEAR);
        assertEquals(10, tween.valueAt(-1));
        assertEquals(15, tween.valueAt(1));
        assertEquals(20, tween.valueAt(3));
    }

    @Test
    void easingControlsInterpolationAndRejectsInvalidInputs() {
        var tween = new Tween(0, 1, 1, Easing.EASE_IN_CUBIC);
        assertEquals(0.125, tween.valueAt(0.5));
        assertThrows(IllegalArgumentException.class, () -> new Tween(0, 1, 0, Easing.LINEAR));
        assertThrows(IllegalArgumentException.class, () -> tween.valueAt(Double.NaN));
    }
}
