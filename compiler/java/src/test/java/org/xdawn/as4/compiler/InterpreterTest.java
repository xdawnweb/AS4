package org.xdawn.as4.compiler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class InterpreterTest {
    @Test
    void evaluatesDeclarationsAndExpressions() {
        List<String> output = new ArrayList<>();
        execute("""
                const base = 40;
                let answer = base + 2;
                print(answer);
                print((8 - 2) / 3);
                print("ready");
                print(true);
                """, output);

        assertEquals(List.of("42", "2", "ready", "true"), output);
    }

    @Test
    void reportsUndefinedNamesAndDuplicateDeclarations() {
        DiagnosticException undefined = assertThrows(DiagnosticException.class,
                () -> execute("print(missing);", new ArrayList<>()));
        assertEquals("Undefined variable 'missing'", undefined.getMessage());

        DiagnosticException duplicate = assertThrows(DiagnosticException.class,
                () -> execute("let value = 1; const value = 2;", new ArrayList<>()));
        assertEquals("Variable 'value' is already declared", duplicate.getMessage());
    }

    @Test
    void reportsDivisionByZeroInsteadOfReturningAValue() {
        DiagnosticException error = assertThrows(DiagnosticException.class,
                () -> execute("print(1 / 0);", new ArrayList<>()));

        assertEquals("Division by zero", error.getMessage());
        assertEquals(new SourceLocation(1, 9), error.location());
    }

    private void execute(String source, List<String> output) {
        Ast.Program program = new Parser(new Lexer(source).scanTokens()).parse();
        new Interpreter(output::add).execute(program);
    }
}
