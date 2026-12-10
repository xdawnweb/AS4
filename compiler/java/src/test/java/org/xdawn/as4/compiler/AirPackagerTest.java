package org.xdawn.as4.compiler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class AirPackagerTest {
    @Test
    void createsAirDescriptorForCompiledSwfAndEscapesMetadata() {
        assertEquals("xyz.xdawnweb.actionscript4", AirPackager.DEFAULT_APPLICATION_ID);
        String descriptor = AirPackager.applicationDescriptor(Path.of("My <AS4> App.as4"));

        assertTrue(descriptor.contains("<id>xyz.xdawnweb.actionscript4</id>"));
        assertTrue(descriptor.contains("<filename>My &lt;AS4&gt; App</filename>"));
        assertTrue(descriptor.contains("<content>program.swf</content>"));
        assertTrue(descriptor.contains("<supportedProfiles>desktop</supportedProfiles>"));
    }
}
