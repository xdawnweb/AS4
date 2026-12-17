package org.xdawn.as4.packaging;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry;
import org.apache.commons.compress.archivers.sevenz.SevenZMethod;
import org.apache.commons.compress.archivers.sevenz.SevenZOutputFile;

public final class As4PackageTool {
    private static final Pattern PACKAGE_NAME = Pattern.compile("[A-Za-z][A-Za-z0-9._-]{0,79}");
    private static final Pattern PACKAGE_VERSION = Pattern.compile("[A-Za-z0-9][A-Za-z0-9.+_-]{0,63}");
    private static final Set<String> GENERATED_DIRECTORIES =
            Set.of(".dart_tool", ".git", "bin", "build", "dist", "node_modules", "obj", "target");

    private As4PackageTool() {
    }

    public static void packageFxpl(String name, String version, Path sourceDirectory, Path output)
            throws IOException {
        validateMetadata(name, version);
        Path sourceRoot = requireDirectory(sourceDirectory);
        List<Path> sources = collectSources(sourceRoot);
        if (sources.isEmpty()) {
            throw new IllegalArgumentException("Framework source directory must not be empty");
        }

        Path outputPath = prepareOutput(output, ".fxpl");
        Path temporary = Files.createTempFile(outputPath.getParent(), ".as4-package-", ".fxpl");
        try {
            try (SevenZOutputFile archive = new SevenZOutputFile(temporary.toFile())) {
                archive.setContentCompression(SevenZMethod.LZMA2);
                addBytes(archive, "fxpl.json", manifest(name, version, sources, sourceRoot));
                for (Path source : sources) {
                    addFile(archive, source, "src/" + sourceRoot.relativize(source).toString().replace('\\', '/'));
                }
            }
            movePackage(temporary, outputPath);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static void validateMetadata(String name, String version) {
        if (name == null || !PACKAGE_NAME.matcher(name).matches()) {
            throw new IllegalArgumentException("Package name must be 1-80 safe filename characters");
        }
        if (version == null || !PACKAGE_VERSION.matcher(version).matches()) {
            throw new IllegalArgumentException("Package version must be 1-64 safe version characters");
        }
    }

    private static Path requireDirectory(Path path) throws IOException {
        Path directory = path.toAbsolutePath().normalize();
        if (!Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalArgumentException("Source path must be a directory: " + path);
        }
        return directory;
    }

    private static List<Path> collectSources(Path sourceRoot) throws IOException {
        List<Path> paths;
        try (var walk = Files.walk(sourceRoot)) {
            paths = walk.filter(path -> !path.equals(sourceRoot))
                    .filter(path -> !isGeneratedPath(sourceRoot.relativize(path)))
                    .sorted(Comparator.comparing(path -> sourceRoot.relativize(path).toString()))
                    .toList();
        }
        List<Path> sources = new ArrayList<>();
        for (Path path : paths) {
            if (Files.isSymbolicLink(path)) {
                throw new IllegalArgumentException("Symbolic links are not allowed in packages: " + path);
            }
            if (Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS)) {
                continue;
            }
            if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
                throw new IllegalArgumentException("Only regular source files can be packaged: " + path);
            }
            sources.add(path);
        }
        return List.copyOf(sources);
    }

    private static boolean isGeneratedPath(Path relativePath) {
        for (Path segment : relativePath) {
            if (GENERATED_DIRECTORIES.contains(segment.toString())) {
                return true;
            }
        }
        return false;
    }

    private static Path prepareOutput(Path output, String extension) throws IOException {
        Path result = output.toAbsolutePath().normalize();
        if (!result.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(extension)) {
            throw new IllegalArgumentException("Output file must use the " + extension + " extension");
        }
        if (result.getParent() != null) {
            Files.createDirectories(result.getParent());
        }
        if (Files.exists(result)) {
            throw new IllegalArgumentException("Refusing to overwrite existing package: " + result);
        }
        return result;
    }

    private static void movePackage(Path temporary, Path output) throws IOException {
        Files.move(temporary, output);
        try {
            Files.setPosixFilePermissions(output, PosixFilePermissions.fromString("rw-r--r--"));
        } catch (UnsupportedOperationException ignored) {
            // Non-POSIX filesystems use their inherited access-control rules.
        }
    }

    private static byte[] manifest(String name, String version, List<Path> sources, Path sourceRoot) {
        StringBuilder json = new StringBuilder();
        json.append("{\n")
                .append("  \"format\": \"FXPL\",\n")
                .append("  \"formatVersion\": 2,\n")
                .append("  \"container\": \"7z\",\n")
                .append("  \"compression\": \"LZMA2\",\n")
                .append("  \"createdBy\": \"Java\",\n")
                .append("  \"name\": \"").append(jsonEscape(name)).append("\",\n")
                .append("  \"version\": \"").append(jsonEscape(version)).append("\",\n")
                .append("  \"kind\": \"framework\",\n")
                .append("  \"sourceFiles\": [");
        for (int index = 0; index < sources.size(); index++) {
            if (index > 0) {
                json.append(',');
            }
            String relative = sourceRoot.relativize(sources.get(index)).toString().replace('\\', '/');
            json.append("\n    \"").append(jsonEscape("src/" + relative)).append('"');
        }
        json.append("\n  ]\n}\n");
        return json.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static String jsonEscape(String value) {
        StringBuilder escaped = new StringBuilder(value.length());
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            switch (character) {
                case '"' -> escaped.append("\\\"");
                case '\\' -> escaped.append("\\\\");
                case '\b' -> escaped.append("\\b");
                case '\f' -> escaped.append("\\f");
                case '\n' -> escaped.append("\\n");
                case '\r' -> escaped.append("\\r");
                case '\t' -> escaped.append("\\t");
                default -> {
                    if (character < 0x20) {
                        escaped.append(String.format(Locale.ROOT, "\\u%04x", (int) character));
                    } else {
                        escaped.append(character);
                    }
                }
            }
        }
        return escaped.toString();
    }

    private static void addBytes(SevenZOutputFile archive, String name, byte[] bytes) throws IOException {
        SevenZArchiveEntry entry = new SevenZArchiveEntry();
        entry.setName(name);
        entry.setSize(bytes.length);
        archive.putArchiveEntry(entry);
        archive.write(bytes);
        archive.closeArchiveEntry();
    }

    private static void addFile(SevenZOutputFile archive, Path file, String name) throws IOException {
        SevenZArchiveEntry entry = archive.createArchiveEntry(file, name);
        archive.putArchiveEntry(entry);
        try (InputStream input = Files.newInputStream(file)) {
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) {
                archive.write(buffer, 0, count);
            }
        }
        archive.closeArchiveEntry();
    }

}
