package org.xdawn.as4.compiler;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.concurrent.TimeUnit;

final class HaxeSwfCompiler {
    private static final int DEFAULT_SWF_VERSION = 11;
    private static final int MIN_SWF_VERSION = 9;
    private static final int MAX_SWF_VERSION = 50;

    void compile(Ast.Program program, Path output, int swfVersion) throws IOException, InterruptedException {
        if (swfVersion < MIN_SWF_VERSION || swfVersion > MAX_SWF_VERSION) {
            throw new IllegalArgumentException(
                    "SWF version must be between " + MIN_SWF_VERSION + " and " + MAX_SWF_VERSION);
        }
        Path target = output.toAbsolutePath().normalize();
        if (!target.getFileName().toString().toLowerCase().endsWith(".swf")) {
            throw new IllegalArgumentException("SWF output file must use the .swf extension");
        }
        Path parent = target.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path temporaryDirectory = Files.createTempDirectory("as4-haxe-swf-");
        try {
            Path source = temporaryDirectory.resolve("AS4Program.hx");
            Path metadata = temporaryDirectory.resolve("as4-swf2-metadata.xml");
            Path temporarySwf = temporaryDirectory.resolve("program.swf");
            Path compilerLog = temporaryDirectory.resolve("haxe.log");
            Files.writeString(source, new As4ToHaxeSource().generate(program), StandardCharsets.UTF_8);
            Files.writeString(metadata, """
                    <?xml version="1.0" encoding="UTF-8"?>
                    <metadata>
                      <title>Xdawn AS4 Compatibility Profile</title>
                      <creator>Xdawn ActionScript 4</creator>
                      <description>Standard SWF AVM2 output for the supported AS4 subset; Ruffle validation is pending.</description>
                    </metadata>
                    """, StandardCharsets.UTF_8);

            List<String> command = List.of(
                    System.getenv().getOrDefault("HAXE_BIN", "haxe"),
                    "-cp", temporaryDirectory.toString(),
                    "-main", "AS4Program",
                    "-swf", temporarySwf.toString(),
                    "-swf-version", Integer.toString(swfVersion),
                    "-D", "swf-metadata=" + metadata);
            Process process = new ProcessBuilder(command)
                    .redirectErrorStream(true)
                    .redirectOutput(compilerLog.toFile())
                    .start();
            if (!process.waitFor(120, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                process.waitFor();
                throw new IOException("Haxe SWF compilation exceeded the 120 second time limit");
            }
            String compilerOutput = Files.readString(compilerLog, StandardCharsets.UTF_8);
            if (process.exitValue() != 0) {
                throw new IOException("Haxe SWF compilation failed:\n" + compilerOutput.strip());
            }
            validateSwf(temporarySwf);
            Files.copy(temporarySwf, target, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            deleteTemporaryDirectory(temporaryDirectory);
        }
    }

    static int defaultSwfVersion() {
        return DEFAULT_SWF_VERSION;
    }

    private void validateSwf(Path swf) throws IOException {
        byte[] header = new byte[8];
        try (var input = Files.newInputStream(swf)) {
            if (input.readNBytes(header, 0, header.length) != header.length ||
                    (header[0] != 'F' && header[0] != 'C' && header[0] != 'Z') ||
                    header[1] != 'W' || header[2] != 'S') {
                String signature = new String(header, 0, 3, StandardCharsets.US_ASCII);
                throw new IOException("Haxe did not produce a valid FWS, CWS, or ZWS file (signature: "
                        + signature + ")");
            }
        }
    }

    private void deleteTemporaryDirectory(Path directory) throws IOException {
        try (var paths = Files.walk(directory)) {
            for (Path path : paths.sorted(java.util.Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(path);
            }
        }
    }
}
