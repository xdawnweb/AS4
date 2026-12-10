package org.xdawn.as4.compiler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import org.junit.jupiter.api.Test;

class SemanticAnalyzerTest {
    @Test
    void infersPrimitiveTypesAndResolvesEarlierDeclarations() {
        Ast.Program program = parse("""
                let answer = 40 + 2;
                const label = "result";
                let enabled = true;
                print(answer);
                print(label);
                print(enabled);
                """);

        SemanticModel model = new SemanticAnalyzer().analyze(program);

        assertEquals(Map.of(
                "answer", SemanticType.NUMBER,
                "label", SemanticType.STRING,
                "enabled", SemanticType.BOOLEAN), model.symbolTypes());
    }

    @Test
    void rejectsUnknownNamesAtTheirUseSite() {
        DiagnosticException error = assertThrows(DiagnosticException.class,
                () -> analyze("print(missing);"));

        assertEquals("Undefined variable 'missing'", error.getMessage());
        assertEquals(new SourceLocation(1, 7), error.location());
    }

    @Test
    void rejectsDuplicateDeclarationsAndSelfReferences() {
        DiagnosticException duplicate = assertThrows(DiagnosticException.class,
                () -> analyze("let value = 1; const value = 2;"));
        assertEquals("Variable 'value' is already declared", duplicate.getMessage());

        DiagnosticException selfReference = assertThrows(DiagnosticException.class,
                () -> analyze("let value = value;"));
        assertEquals("Undefined variable 'value'", selfReference.getMessage());
    }

    @Test
    void rejectsNonNumericArithmeticAtTheOperator() {
        DiagnosticException error = assertThrows(DiagnosticException.class,
                () -> analyze("print(\"one\" + 1);"));

        assertEquals("Operator '+' requires Number operands; found String and Number", error.getMessage());
        assertEquals(new SourceLocation(1, 13), error.location());
    }

    @Test
    void rejectsNonNumericUnaryOperands() {
        DiagnosticException error = assertThrows(DiagnosticException.class,
                () -> analyze("print(-false);"));

        assertEquals("Unary '-' requires a Number operand; found Boolean", error.getMessage());
    }

    private SemanticModel analyze(String source) {
        return new SemanticAnalyzer().analyze(parse(source));
    }

    private Ast.Program parse(String source) {
        return new Parser(new Lexer(source).scanTokens()).parse();
    }
}
