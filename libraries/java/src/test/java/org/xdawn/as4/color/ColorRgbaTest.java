package org.xdawn.as4.color;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class ColorRgbaTest {
    @Test
    void convertsNormalizedChannelsToArgb() {
        assertEquals(0x80ff0080, new ColorRgba(1, 0, 0.5, 0.5).toArgb());
        assertThrows(IllegalArgumentException.class, () -> new ColorRgba(-0.1, 0, 0, 1));
    }
}
