package org.xdawn.as4.compiler;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipFile;

final class AirPackager {
    static final String DEFAULT_APPLICATION_ID = "xyz.xdawnweb.actionscript4";

    void packageAir(
            Ast.Program program,
            Path sourcePath,
            Path output,
            Path certificate
    ) throws IOException, InterruptedException {
        Path target = output.toAbsolutePath().normalize();
        if (!target.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".air")) {
            throw new IllegalArgumentException("AIR output file must use the .air extension");
        }
        if (Files.exists(target)) {
            throw new IllegalArgumentException("Refusing to overwrite existing AIR package: " + target);
        }
        Path certificatePath = certificate.toAbsolutePath().normalize();
        if (!Files.isRegularFile(certificatePath)) {
            throw new IllegalArgumentException("AIR signing certificate must be an existing regular file");
        }
        String adt = adtExecutable();
        Path parent = target.getParent();
        Files.createDirectories(parent);
        Path temporaryDirectory = Files.createTempDirectory(parent, ".as4-air-");
        try {
            Path swf = temporaryDirectory.resolve("program.swf");
            Path descriptor = temporaryDirectory.resolve("application.xml");
            Path temporaryAir = temporaryDirectory.resolve("application.air");
            Path adtLog = temporaryDirectory.resolve("adt.log");
            new HaxeSwfCompiler().compile(program, swf, HaxeSwfCompiler.defaultSwfVersion());
            Files.writeString(
                    descriptor,
                    applicationDescriptor(sourcePath),
                    StandardCharsets.UTF_8);

            String password = signingPassword();
            List<String> command = List.of(
                    adt,
                    "-package",
                    "-target", "air",
                    "-storetype", "pkcs12",
                    "-keystore", certificatePath.toString(),
                    "-storepass", password,
                    temporaryAir.toString(),
                    descriptor.toString(),
                    swf.toString());
            Process process = new ProcessBuilder(command)
                    .redirectErrorStream(true)
                    .redirectOutput(adtLog.toFile())
                    .start();
            boolean finished;
            try {
                finished = process.waitFor(180, TimeUnit.SECONDS);
            } catch (InterruptedException exception) {
                process.destroyForcibly();
                process.waitFor();
                throw exception;
            }
            if (!finished) {
                process.destroyForcibly();
                process.waitFor();
                throw new IOException("AIR SDK packaging exceeded the 180 second time limit");
            }
            String adtOutput = Files.readString(adtLog, StandardCharsets.UTF_8);
            if (process.exitValue() != 0) {
                throw new IOException("AIR SDK packaging failed:\n" + redactPassword(adtOutput, password).strip());
            }
            validateAir(temporaryAir);
            Files.move(temporaryAir, target);
        } finally {
            deleteTemporaryDirectory(temporaryDirectory);
        }
    }

    static String applicationDescriptor(Path sourcePath) {
        String filename = sourcePath.getFileName().toString();
        int extension = filename.lastIndexOf('.');
        if (extension > 0) {
            filename = filename.substring(0, extension);
        }
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <application xmlns="http://ns.adobe.com/air/application/3.1">
                  <id>%s</id>
                  <versionNumber>1.0.0</versionNumber>
                  <filename>%s</filename>
                  <initialWindow>
                    <content>program.swf</content>
                    <visible>true</visible>
                    <width>800</width>
                    <height>600</height>
                  </initialWindow>
                  <supportedProfiles>desktop</supportedProfiles>
                </application>
                """.formatted(xmlEscape(DEFAULT_APPLICATION_ID), xmlEscape(filename));
    }

    private String adtExecutable() throws IOException {
        String configured = System.getenv("AS4_ADT_BIN");
        if (configured != null && !configured.isBlank()) {
            return configured;
        }
        String sdkHome = System.getenv("AIR_SDK_HOME");
        if (sdkHome == null || sdkHome.isBlank()) {
            throw new IOException("AIR SDK not configured; set AIR_SDK_HOME or AS4_ADT_BIN");
        }
        Path executable = Path.of(sdkHome, "bin", isWindows() ? "adt.bat" : "adt");
        if (!Files.isRegularFile(executable)) {
            throw new IOException("AIR ADT executable not found: " + executable);
        }
        if (isWindows()) {
            throw new IOException(
                    "On Windows, configure AS4_ADT_BIN to an executable ADT launcher; batch launchers are not supported");
        }
        return executable.toString();
    }

    private String signingPassword() throws IOException {
        String password = System.getenv("AS4_AIR_CERT_PASSWORD");
        if (password != null && !password.isEmpty()) {
            return password;
        }
        var console = System.console();
        if (console == null) {
            throw new IOException(
                    "AIR certificate password is required; set AS4_AIR_CERT_PASSWORD or run from an interactive terminal");
        }
        char[] input = console.readPassword("AIR certificate password: ");
        if (input == null || input.length == 0) {
            throw new IOException("AIR certificate password was not provided");
        }
        try {
            return new String(input);
        } finally {
            java.util.Arrays.fill(input, '\0');
        }
    }

    private void validateAir(Path air) throws IOException {
        if (!Files.isRegularFile(air) || Files.size(air) == 0) {
            throw new IOException("AIR SDK did not produce an AIR package");
        }
        try (ZipFile archive = new ZipFile(air.toFile())) {
            if (archive.getEntry("META-INF/AIR/application.xml") == null ||
                    archive.getEntry("META-INF/AIR/signatures.xml") == null) {
                throw new IOException("AIR SDK output is missing application metadata or package signatures");
            }
        }
    }

    private String redactPassword(String output, String password) {
        return password.isEmpty() ? output : output.replace(password, "[REDACTED]");
    }

    private boolean isWindows() {
        return System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win");
    }

    private static String xmlEscape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&apos;");
    }

    private void deleteTemporaryDirectory(Path directory) throws IOException {
        try (var paths = Files.walk(directory)) {
            for (Path path : paths.sorted(java.util.Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(path);
            }
        }
    }
}
