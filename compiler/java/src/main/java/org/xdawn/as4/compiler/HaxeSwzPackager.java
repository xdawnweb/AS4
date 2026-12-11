package org.xdawn.as4.compiler;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipFile;

final class HaxeSwzPackager {
    void packageSwz(Path sourceSwf, Path output) throws IOException, InterruptedException {
        Path source = sourceSwf.toAbsolutePath().normalize();
        Path target = output.toAbsolutePath().normalize();
        if (!Files.isRegularFile(source)) {
            throw new IllegalArgumentException("Source SWF must be an existing regular file");
        }
        if (!target.getFileName().toString().toLowerCase().endsWith(".swz")) {
            throw new IllegalArgumentException("SWZ output file must use the .swz extension");
        }
        if (Files.exists(target)) {
            throw new IllegalArgumentException("Refusing to overwrite an existing SWZ cache");
        }

        Path parent = target.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path temporaryDirectory = Files.createTempDirectory(parent, ".as4-swz-");
        try {
            Path temporarySwz = temporaryDirectory.resolve("cache.swz");
            Path compilerLog = temporaryDirectory.resolve("haxe.log");
            Path haxeSources = Path.of(System.getenv().getOrDefault(
                    "AS4_HAXE_SOURCE_PATH", Path.of("modules", "haxe", "src").toString()))
                    .toAbsolutePath().normalize();
            if (!Files.isDirectory(haxeSources)) {
                throw new IOException("Haxe source directory not found: " + haxeSources
                        + " (set AS4_HAXE_SOURCE_PATH to the modules/haxe/src directory)");
            }

            List<String> command = List.of(
                    System.getenv().getOrDefault("HAXE_BIN", "haxe"),
                    "-cp", haxeSources.toString(),
                    "--run", "as4.packaging.SwzCacheMain",
                    source.toString(), temporarySwz.toString());
            Process process = new ProcessBuilder(command)
                    .redirectErrorStream(true)
                    .redirectOutput(compilerLog.toFile())
                    .start();
            if (!process.waitFor(120, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                process.waitFor();
                throw new IOException("Haxe SWZ packaging exceeded the 120 second time limit");
            }
            String compilerOutput = Files.readString(compilerLog, StandardCharsets.UTF_8);
            if (process.exitValue() != 0) {
                throw new IOException("Haxe SWZ packaging failed:\n" + compilerOutput.strip());
            }
            validateSwz(temporarySwz);
            Files.move(temporarySwz, target);
        } finally {
            try (var paths = Files.walk(temporaryDirectory)) {
                for (Path path : paths.sorted(java.util.Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(path);
                }
            }
        }
    }

    private void validateSwz(Path swz) throws IOException {
        try (ZipFile archive = new ZipFile(swz.toFile())) {
            if (archive.getEntry("cache.json") == null || archive.getEntry("program.swf") == null) {
                throw new IOException("Haxe produced an invalid AS4 SWZ cache archive");
            }
        }
    }
}
