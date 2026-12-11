package org.xdawn.as4.compiler;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class LexerTest {
    @Test
    void recognizesKeywordsNumbersStringsAndComments() {
        List<Token> tokens = new Lexer("""
                const total = 12.5; // a total
                print("value\\n");
                """).scanTokens();

        assertEquals(List.of(
                TokenType.CONST, TokenType.IDENTIFIER, TokenType.EQUAL, TokenType.NUMBER,
                TokenType.SEMICOLON, TokenType.PRINT, TokenType.LEFT_PAREN, TokenType.STRING,
                TokenType.RIGHT_PAREN, TokenType.SEMICOLON, TokenType.EOF),
                tokens.stream().map(Token::type).toList());
        assertEquals("value\n", tokens.get(7).literal());
    }

    @Test
    void reportsUnexpectedCharactersAtTheirSourceLocation() {
        DiagnosticException error = org.junit.jupiter.api.Assertions.assertThrows(
                DiagnosticException.class, () -> new Lexer("let x = @;").scanTokens());

        assertEquals(new SourceLocation(1, 9), error.location());
        assertEquals("Unexpected character '@'", error.getMessage());
    }
}
