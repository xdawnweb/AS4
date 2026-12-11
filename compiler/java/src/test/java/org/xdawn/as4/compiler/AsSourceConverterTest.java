package org.xdawn.as4.compiler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AsSourceConverterTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void convertsSupportedTypedDeclarationsAndTraceStatements() {
        String converted = AsSourceConverter.convert("""
                // AS3 source
                var answer:int = 40 + 2;
                const message:String = "ready";
                trace(answer);
                """);

        assertEquals("""
                // AS3 source
                let answer = 40 + 2;
                const message = "ready";
                print(answer);
                """, converted);
        new SemanticAnalyzer().analyze(new Parser(new Lexer(converted).scanTokens()).parse());
    }

    @Test
    void rejectsUnsupportedActionScriptInsteadOfProducingInvalidAs4() {
        assertThrows(IllegalArgumentException.class,
                () -> AsSourceConverter.convert("function run():void {}"));
    }

    @Test
    void cliConvertsAndValidatesSourceWithoutOverwritingOutput() throws Exception {
        Path input = temporaryDirectory.resolve("input.as");
        Path output = temporaryDirectory.resolve("build/output.as4");
        Files.writeString(input, "var answer:int = 42;\ntrace(answer);\n");
        var standardOutput = new ByteArrayOutputStream();
        var standardError = new ByteArrayOutputStream();

        assertEquals(0, Main.run(
                new String[] {"convert-as", input.toString(), output.toString()},
                new PrintStream(standardOutput, true, StandardCharsets.UTF_8),
                new PrintStream(standardError, true, StandardCharsets.UTF_8)));
        assertEquals("let answer = 42;\nprint(answer);\n", Files.readString(output));
        assertEquals(1, Main.run(
                new String[] {"convert-as", input.toString(), output.toString()},
                new PrintStream(standardOutput, true, StandardCharsets.UTF_8),
                new PrintStream(standardError, true, StandardCharsets.UTF_8)));
        assertEquals("let answer = 42;\nprint(answer);\n", Files.readString(output));
    }
}
