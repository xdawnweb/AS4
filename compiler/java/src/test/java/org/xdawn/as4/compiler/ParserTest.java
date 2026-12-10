package org.xdawn.as4.compiler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class ParserTest {
    @Test
    void parsesDeclarationsPrintAndOperatorPrecedence() {
        Ast.Program program = parse("""
                const answer = 1 + 2 * 3;
                print(answer);
                """);

        assertEquals(2, program.statements().size());
        Ast.VariableDeclaration declaration = assertInstanceOf(
                Ast.VariableDeclaration.class, program.statements().getFirst());
        assertEquals("answer", declaration.name());
        assertEquals(true, declaration.constant());

        Ast.Binary addition = assertInstanceOf(Ast.Binary.class, declaration.initializer());
        assertEquals(TokenType.PLUS, addition.operator());
        Ast.Binary multiplication = assertInstanceOf(Ast.Binary.class, addition.right());
        assertEquals(TokenType.STAR, multiplication.operator());
    }

    @Test
    void reportsMissingSemicolonAtEndOfInput() {
        DiagnosticException error = assertThrows(DiagnosticException.class,
                () -> parse("let value = 5"));

        assertEquals(new SourceLocation(1, 14), error.location());
        assertEquals("Expected ';' after variable declaration", error.getMessage());
    }

    private Ast.Program parse(String source) {
        return new Parser(new Lexer(source).scanTokens()).parse();
    }
}
