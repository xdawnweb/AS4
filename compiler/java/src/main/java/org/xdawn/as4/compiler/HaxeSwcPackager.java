package org.xdawn.as4.compiler;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipFile;

final class HaxeSwcPackager {
    void packageSwc(Path swf, Path catalog, Path sources, Path output) throws IOException, InterruptedException {
        Path target = output.toAbsolutePath().normalize();
        if (!target.getFileName().toString().toLowerCase().endsWith(".swc")) {
            throw new IllegalArgumentException("SWC output file must use the .swc extension");
        }
        if (Files.exists(target)) {
            throw new IllegalArgumentException("Refusing to overwrite an existing SWC package");
        }

        Path haxeSources = Path.of(System.getenv().getOrDefault(
                "AS4_HAXE_SOURCE_PATH", Path.of("modules", "haxe", "src").toString()))
                .toAbsolutePath().normalize();
        if (!Files.isDirectory(haxeSources)) {
            throw new IOException("Haxe source directory not found: " + haxeSources
                    + " (set AS4_HAXE_SOURCE_PATH to the modules/haxe/src directory)");
        }
        Path parent = target.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path temporaryDirectory = Files.createTempDirectory(parent, ".as4-swc-");
        try {
            Path temporarySwc = temporaryDirectory.resolve("package.swc");
            Path compilerLog = temporaryDirectory.resolve("haxe.log");
            List<String> command = List.of(
                    System.getenv().getOrDefault("HAXE_BIN", "haxe"),
                    "-cp", haxeSources.toString(),
                    "--run", "as4.packaging.SwcPackagerMain",
                    swf.toAbsolutePath().normalize().toString(),
                    catalog.toAbsolutePath().normalize().toString(),
                    sources.toAbsolutePath().normalize().toString(),
                    temporarySwc.toString());
            Process process = new ProcessBuilder(command)
                    .redirectErrorStream(true)
                    .redirectOutput(compilerLog.toFile())
                    .start();
            if (!process.waitFor(120, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                process.waitFor();
                throw new IOException("Haxe SWC packaging exceeded the 120 second time limit");
            }
            String compilerOutput = Files.readString(compilerLog, StandardCharsets.UTF_8);
            if (process.exitValue() != 0) {
                throw new IOException("Haxe SWC packaging failed:\n" + compilerOutput.strip());
            }
            validateSwc(temporarySwc);
            try {
                Files.move(temporarySwc, target);
            } catch (java.nio.file.FileAlreadyExistsException exception) {
                throw new IllegalArgumentException("Refusing to overwrite an existing SWC package", exception);
            }
        } finally {
            try (var paths = Files.walk(temporaryDirectory)) {
                for (Path path : paths.sorted(java.util.Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(path);
                }
            }
        }
    }

    private void validateSwc(Path swc) throws IOException {
        try (ZipFile archive = new ZipFile(swc.toFile())) {
            if (archive.getEntry("library.swf") == null ||
                    archive.getEntry("catalog.xml") == null ||
                    archive.stream().noneMatch(entry -> entry.getName().startsWith("src/"))) {
                throw new IOException("Haxe produced an invalid SWC archive");
            }
        }
    }
}
