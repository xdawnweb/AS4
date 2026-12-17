package org.xdawn.as4.compiler;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        int exitCode = run(args, System.out, System.err);
        if (exitCode != 0) {
            System.exit(exitCode);
        }
    }

    static int run(String[] args, java.io.PrintStream out, java.io.PrintStream err) {
        if (args.length > 0 && args[0].equals("policy")) {
            return new SecurityPolicyCommand().run(args, out, err);
        }
        if (args.length > 0 && args[0].equals("convert-as")) {
            return convertActionScript(args, out, err);
        }
        if (args.length > 0 && args[0].equals("compile-swf")) {
            if (args.length < 3 || args.length > 4) {
                err.println("Usage: as4 compile-swf <source.as4> <output.swf> [swf-version]");
                return 2;
            }
            int swfVersion;
            try {
                swfVersion = args.length == 4 ? Integer.parseInt(args[3]) : HaxeSwfCompiler.defaultSwfVersion();
            } catch (NumberFormatException exception) {
                err.println("as4: SWF version must be an integer");
                return 2;
            }
            Path sourcePath = Path.of(args[1]);
            try {
                Ast.Program program = parseAndAnalyze(sourcePath);
                new HaxeSwfCompiler().compile(program, Path.of(args[2]), swfVersion);
                out.println("Standard SWF created; Ruffle compatibility is unverified: " + args[2]);
                return 0;
            } catch (IOException | InterruptedException | IllegalArgumentException | DiagnosticException exception) {
                if (exception instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
                err.println("as4: SWF compilation failed: " + exception.getMessage());
                return 1;
            }
        }
        if (args.length > 0 && args[0].equals("package-swz")) {
            if (args.length != 3) {
                err.println("Usage: as4 package-swz <source.swf> <output.swz>");
                return 2;
            }
            try {
                new HaxeSwzPackager().packageSwz(Path.of(args[1]), Path.of(args[2]));
                out.println("AS4 SWF cache created: " + args[2]);
                return 0;
            } catch (IOException | InterruptedException | IllegalArgumentException exception) {
                if (exception instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
                err.println("as4: SWZ packaging failed: " + exception.getMessage());
                return 1;
            }
        }
        if (args.length > 0 && args[0].equals("package-air")) {
            if (args.length != 4) {
                err.println("Usage: as4 package-air <source.as4> <output.air> <certificate.p12>");
                return 2;
            }
            Path sourcePath = Path.of(args[1]);
            try {
                Ast.Program program = parseAndAnalyze(sourcePath);
                new AirPackager().packageAir(program, sourcePath, Path.of(args[2]), Path.of(args[3]));
                out.println("Signed Adobe AIR application created: " + args[2]);
                return 0;
            } catch (IOException | InterruptedException | IllegalArgumentException | DiagnosticException exception) {
                if (exception instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
                err.println("as4: AIR packaging failed: " + exception.getMessage());
                return 1;
            }
        }
        if (args.length > 0 && args[0].equals("package-fxpl")) {
            if (args.length != 5) {
                err.println("Usage: as4 package-fxpl <name> <version> <source-dir> <output.fxpl>");
                return 2;
            }
            try {
                HaxeSwcPackager.run(List.of("create-fxpl", args[1], args[2], Path.of(args[3]).toAbsolutePath().normalize().toString(), Path.of(args[4]).toAbsolutePath().normalize().toString()));
                out.println("FXPL framework package created: " + args[4]);
                return 0;
            } catch (IOException | InterruptedException | IllegalArgumentException exception) {
                if (exception instanceof InterruptedException) Thread.currentThread().interrupt();
                err.println("as4: FXPL packaging failed: " + exception.getMessage());
                return 1;
            }
        }
        if (args.length > 0 && args[0].equals("package-list")) {
            if (args.length != 2) { err.println("Usage: as4 package-list <package>"); return 2; }
            try { HaxeSwcPackager.run(List.of("list", Path.of(args[1]).toAbsolutePath().normalize().toString())); return 0; }
            catch (IOException | InterruptedException | IllegalArgumentException e) {
                if (e instanceof InterruptedException) Thread.currentThread().interrupt();
                err.println("as4: package listing failed: " + e.getMessage()); return 1;
            }
        }
        if (args.length > 0 && args[0].equals("package-validate")) {
            if (args.length != 2) { err.println("Usage: as4 package-validate <package>"); return 2; }
            try { HaxeSwcPackager.run(List.of("validate", Path.of(args[1]).toAbsolutePath().normalize().toString())); return 0; }
            catch (IOException | InterruptedException | IllegalArgumentException e) {
                if (e instanceof InterruptedException) Thread.currentThread().interrupt();
                err.println("as4: package validation failed: " + e.getMessage()); return 1;
            }
        }
        if (args.length > 0 && args[0].equals("package-extract")) {
            if (args.length != 4) { err.println("Usage: as4 package-extract <package> <entry> <output>"); return 2; }
            try { HaxeSwcPackager.run(List.of("extract", Path.of(args[1]).toAbsolutePath().normalize().toString(), args[2], Path.of(args[3]).toAbsolutePath().normalize().toString())); return 0; }
            catch (IOException | InterruptedException | IllegalArgumentException e) {
                if (e instanceof InterruptedException) Thread.currentThread().interrupt();
                err.println("as4: package extraction failed: " + e.getMessage()); return 1;
            }
        }
        if (args.length > 0 && args[0].equals("package-put")) {
            if (args.length != 4) { err.println("Usage: as4 package-put <package> <entry> <source>"); return 2; }
            try { HaxeSwcPackager.run(List.of("put", Path.of(args[1]).toAbsolutePath().normalize().toString(), args[2], Path.of(args[3]).toAbsolutePath().normalize().toString())); return 0; }
            catch (IOException | InterruptedException | IllegalArgumentException e) {
                if (e instanceof InterruptedException) Thread.currentThread().interrupt();
                err.println("as4: package update failed: " + e.getMessage()); return 1;
            }
        }
        if (args.length > 0 && args[0].equals("package-remove")) {
            if (args.length != 3) { err.println("Usage: as4 package-remove <package> <entry>"); return 2; }
            try { HaxeSwcPackager.run(List.of("remove", Path.of(args[1]).toAbsolutePath().normalize().toString(), args[2])); return 0; }
            catch (IOException | InterruptedException | IllegalArgumentException e) {
                if (e instanceof InterruptedException) Thread.currentThread().interrupt();
                err.println("as4: package removal failed: " + e.getMessage()); return 1;
            }
        }
        if (args.length > 0 && args[0].equals("package-swc")) {
            if (args.length != 5) {
                err.println("Usage: as4 package-swc <library.swf> <catalog.xml> <source-dir> <output.swc>");
                return 2;
            }
            try {
                new HaxeSwcPackager().packageSwc(
                        Path.of(args[1]), Path.of(args[2]), Path.of(args[3]), Path.of(args[4]));
                out.println("Haxe SWC library package created: " + args[4]);
                return 0;
            } catch (IOException | InterruptedException | IllegalArgumentException exception) {
                if (exception instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
                err.println("as4: SWC packaging failed: " + exception.getMessage());
                return 1;
            }
        }
        if (args.length != 2 || !(args[0].equals("check") || args[0].equals("run"))) {
            err.println("Usage: as4 <check|run> <source-file> | convert-as <source.as> <output.as4> | compile-swf <source.as4> <output.swf> [swf-version] | package-swz <source.swf> <output.swz> | package-air <source.as4> <output.air> <certificate.p12> | package-fxpl <name> <version> <source-dir> <output.fxpl> | package-swc <library.swf> <catalog.xml> <source-dir> <output.swc> | package-list <package> | package-validate <package> | package-extract <package> <entry> <output> | package-put <package> <entry> <source> | package-remove <package> <entry> | policy <keygen|create|compile|add|verify> ...");
            return 2;
        }

        Path sourcePath = Path.of(args[1]);
        try {
            Ast.Program program = parseAndAnalyze(sourcePath);
            if (args[0].equals("check")) {
                out.println("Check OK: " + sourcePath);
            } else {
                new Interpreter(out::println).execute(program);
            }
            return 0;
        } catch (DiagnosticException exception) {
            err.println(sourcePath + ":" + exception.location() + ": error: " + exception.getMessage());
            return 1;
        } catch (IOException exception) {
            err.println("as4: cannot read '" + sourcePath + "': " + exception.getMessage());
            return 1;
        }
    }

    private static Ast.Program parseAndAnalyze(Path sourcePath) throws IOException {
        String source = Files.readString(sourcePath, StandardCharsets.UTF_8);
        return parseAndAnalyzeSource(source);
    }

    private static int convertActionScript(String[] args, java.io.PrintStream out, java.io.PrintStream err) {
        if (args.length != 3) {
            err.println("Usage: as4 convert-as <source.as> <output.as4>");
            return 2;
        }
        Path sourcePath = Path.of(args[1]);
        Path outputPath = Path.of(args[2]);
        if (!sourcePath.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".as")
                || !outputPath.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".as4")) {
            err.println("as4: source must use .as and output must use .as4");
            return 2;
        }
        try {
            String converted = AsSourceConverter.convert(Files.readString(sourcePath, StandardCharsets.UTF_8));
            parseAndAnalyzeSource(converted);
            Path absoluteOutput = outputPath.toAbsolutePath().normalize();
            if (Files.exists(absoluteOutput)) {
                throw new IllegalArgumentException("Refusing to overwrite existing file: " + outputPath);
            }
            if (absoluteOutput.getParent() != null) {
                Files.createDirectories(absoluteOutput.getParent());
            }
            Files.writeString(absoluteOutput, converted, StandardCharsets.UTF_8,
                    java.nio.file.StandardOpenOption.CREATE_NEW,
                    java.nio.file.StandardOpenOption.WRITE);
            out.println("Converted ActionScript subset to validated AS4 source: " + outputPath);
            return 0;
        } catch (IOException | IllegalArgumentException | DiagnosticException exception) {
            err.println("as4: ActionScript conversion failed: " + exception.getMessage());
            return 1;
        }
    }

    private static Ast.Program parseAndAnalyzeSource(String source) {
        List<Token> tokens = new Lexer(source).scanTokens();
        Ast.Program program = new Parser(tokens).parse();
        new SemanticAnalyzer().analyze(program);
        return program;
    }
}
