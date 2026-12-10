package org.xdawn.as4.integrity

import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ArtifactManifestTest {
    @Test
    fun recordsStableSha256AndSortsManifestEntries() {
        val directory = Files.createTempDirectory("as4-integrity-test")
        try {
            val second = directory.resolve("b.swf")
            val first = directory.resolve("a.swf")
            Files.writeString(second, "second")
            Files.writeString(first, "hello")

            assertEquals(
                "2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824",
                Sha256.of(first),
            )
            assertEquals(listOf("a.swf", "b.swf"), ArtifactManifest.recordAll(listOf(second, first)).map { it.name })
            assertFailsWith<IllegalArgumentException> {
                ArtifactManifest.recordAll(listOf(first, directory.resolve("./a.swf")))
            }
        } finally {
            Files.walk(directory).use { paths ->
                paths.sorted(Comparator.reverseOrder()).forEach(Files::deleteIfExists)
            }
        }
    }
}
