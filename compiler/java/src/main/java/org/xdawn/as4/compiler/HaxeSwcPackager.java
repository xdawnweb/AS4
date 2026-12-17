package org.xdawn.as4.compiler;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Launches the Haxe-owned package engine; Java does not read or write SWC/FXPL archives. */
final class HaxeSwcPackager {
    void packageSwc(Path swf, Path catalog, Path sources, Path output) throws IOException, InterruptedException {
        run(List.of("create-swc", swf.toAbsolutePath().normalize().toString(),
                catalog.toAbsolutePath().normalize().toString(),
                sources.toAbsolutePath().normalize().toString(),
                output.toAbsolutePath().normalize().toString()));
    }

    static void run(List<String> args) throws IOException, InterruptedException {
        Path haxeSources = Path.of(System.getenv().getOrDefault(
                "AS4_HAXE_SOURCE_PATH", Path.of("modules", "haxe", "src").toString()))
                .toAbsolutePath().normalize();
        if (!Files.isDirectory(haxeSources)) {
            throw new IOException("Haxe source directory not found: " + haxeSources);
        }
        List<String> command = new ArrayList<>();
        command.add(System.getenv().getOrDefault("HAXE_BIN", "haxe"));
        command.add("-cp");
        command.add(haxeSources.toString());
        command.add("--run");
        command.add("as4.packaging.PackageManagerMain");
        command.addAll(args);
        Path log = Files.createTempFile("as4-haxe-package-", ".log");
        try {
            Process process = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(log.toFile()).start();
            if (!process.waitFor(120, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                process.waitFor();
                throw new IOException("Haxe package operation timed out after 120 seconds");
            }
            String output = Files.readString(log, StandardCharsets.UTF_8);
            if (process.exitValue() != 0) throw new IOException(output.strip());
            if (!output.isBlank()) System.out.print(output);
        } finally {
            Files.deleteIfExists(log);
        }
    }
}
