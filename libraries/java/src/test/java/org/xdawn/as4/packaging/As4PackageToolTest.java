package org.xdawn.as4.packaging;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.compress.archivers.sevenz.SevenZFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class As4PackageToolTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void createsSevenZipFxplPackageContainingManifestAndSources() throws Exception {
        Path sources = Files.createDirectories(temporaryDirectory.resolve("source"));
        Files.writeString(sources.resolve("Framework.java"), "class Framework {}");
        Path dartBuild = Files.createDirectories(sources.resolve(".dart_tool"));
        Files.writeString(dartBuild.resolve("package_config.json"), "{}");
        Path javaBuild = Files.createDirectories(sources.resolve("target/classes"));
        Files.writeString(javaBuild.resolve("Framework.class"), "generated");
        Path dotnetBuild = Files.createDirectories(sources.resolve("bin/Release"));
        Files.writeString(dotnetBuild.resolve("Framework.dll"), "generated");
        Path dotnetIntermediate = Files.createDirectories(sources.resolve("obj/Release"));
        Files.writeString(dotnetIntermediate.resolve("project.assets.json"), "generated");
        Path packageFile = temporaryDirectory.resolve("sample.fxpl");

        As4PackageTool.packageFxpl("sample-framework", "1.2.0", sources, packageFile);

        try (var input = Files.newInputStream(packageFile)) {
            assertArrayEquals(new byte[] {0x37, 0x7a, (byte) 0xbc, (byte) 0xaf, 0x27, 0x1c},
                    input.readNBytes(6));
        }
        List<String> entries = new ArrayList<>();
        String manifest = null;
        String packagedSource = null;
        try (SevenZFile archive = SevenZFile.builder().setFile(packageFile.toFile()).get()) {
            var entry = archive.getNextEntry();
            while (entry != null) {
                entries.add(entry.getName());
                var contents = new ByteArrayOutputStream();
                drain(archive, contents);
                if (entry.getName().equals("fxpl.json")) {
                    manifest = contents.toString(StandardCharsets.UTF_8);
                } else if (entry.getName().equals("src/Framework.java")) {
                    packagedSource = contents.toString(StandardCharsets.UTF_8);
                }
                entry = archive.getNextEntry();
            }
        }

        assertEquals(List.of("fxpl.json", "src/Framework.java"), entries);
        assertTrue(manifest.contains("\"kind\": \"framework\""));
        assertTrue(manifest.contains("\"formatVersion\": 2"));
        assertTrue(manifest.contains("\"container\": \"7z\""));
        assertTrue(manifest.contains("\"compression\": \"LZMA2\""));
        assertTrue(manifest.contains("\"name\": \"sample-framework\""));
        assertEquals("class Framework {}", packagedSource);
        assertFalse(Files.exists(temporaryDirectory.resolve("overwritten.fxpl")));
    }

    @Test
    void rejectsUnsupportedFilesAndRefusesToOverwrite() throws Exception {
        Path sources = Files.createDirectories(temporaryDirectory.resolve("source"));
        Files.writeString(sources.resolve("Framework.java"), "class Framework {}");
        assertThrows(IllegalArgumentException.class, () ->
                As4PackageTool.packageFxpl("../unsafe", "1.0", sources,
                        temporaryDirectory.resolve("unsafe.fxpl")));

        Path output = temporaryDirectory.resolve("existing.fxpl");
        Files.writeString(output, "keep");
        assertThrows(IllegalArgumentException.class, () ->
                As4PackageTool.packageFxpl("framework", "1.0", sources, output));
        assertEquals("keep", Files.readString(output));

    }

    private static void drain(SevenZFile archive, ByteArrayOutputStream output) throws Exception {
        byte[] buffer = new byte[4096];
        int count;
        while ((count = archive.read(buffer)) != -1) {
            output.write(buffer, 0, count);
        }
    }
}
