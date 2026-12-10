package org.xdawn.as4.assets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class AssetKeyTest {
    @Test
    void normalizesSafeRelativePathsAndRejectsTraversal() {
        assertEquals("textures/hero.png", new AssetKey("./textures//hero.png").value());
        assertThrows(IllegalArgumentException.class, () -> new AssetKey("../secret"));
        assertThrows(IllegalArgumentException.class, () -> new AssetKey("/absolute/path"));
    }
}
