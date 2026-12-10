package org.xdawn.as4.compiler;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

final class Lexer {
    private final String source;
    private final List<Token> tokens = new ArrayList<>();
    private int start;
    private int current;
    private int line = 1;
    private int column = 1;
    private int startLine = 1;
    private int startColumn = 1;

    Lexer(String source) {
        this.source = source;
    }

    List<Token> scanTokens() {
        while (!isAtEnd()) {
            start = current;
            startLine = line;
            startColumn = column;
            scanToken();
        }
        tokens.add(new Token(TokenType.EOF, "", null, new SourceLocation(line, column)));
        return List.copyOf(tokens);
    }

    private void scanToken() {
        char character = advance();
        switch (character) {
            case ' ', '\r', '\t' -> { }
            case '\n' -> { }
            case '+' -> addToken(TokenType.PLUS);
            case '-' -> addToken(TokenType.MINUS);
            case '*' -> addToken(TokenType.STAR);
            case '=' -> addToken(TokenType.EQUAL);
            case ';' -> addToken(TokenType.SEMICOLON);
            case '(' -> addToken(TokenType.LEFT_PAREN);
            case ')' -> addToken(TokenType.RIGHT_PAREN);
            case '/' -> {
                if (match('/')) {
                    while (peek() != '\n' && !isAtEnd()) {
                        advance();
                    }
                } else {
                    addToken(TokenType.SLASH);
                }
            }
            case '"' -> string();
            default -> {
                if (isDigit(character)) {
                    number();
                } else if (isIdentifierStart(character)) {
                    identifier();
                } else {
                    throw error("Unexpected character '" + character + "'");
                }
            }
        }
    }

    private void identifier() {
        while (isIdentifierPart(peek())) {
            advance();
        }
        String text = source.substring(start, current);
        TokenType type = switch (text) {
            case "let" -> TokenType.LET;
            case "const" -> TokenType.CONST;
            case "print" -> TokenType.PRINT;
            case "true" -> TokenType.TRUE;
            case "false" -> TokenType.FALSE;
            default -> TokenType.IDENTIFIER;
        };
        Object literal = switch (type) {
            case TRUE -> Boolean.TRUE;
            case FALSE -> Boolean.FALSE;
            default -> null;
        };
        tokens.add(new Token(type, text, literal, location()));
    }

    private void number() {
        while (isDigit(peek())) {
            advance();
        }
        if (peek() == '.' && isDigit(peekNext())) {
            advance();
            while (isDigit(peek())) {
                advance();
            }
        }
        String text = source.substring(start, current);
        tokens.add(new Token(TokenType.NUMBER, text, new BigDecimal(text), location()));
    }

    private void string() {
        StringBuilder value = new StringBuilder();
        while (!isAtEnd() && peek() != '"') {
            char character = advance();
            if (character == '\n' || character == '\r') {
                throw error("String literals cannot contain line breaks");
            }
            if (character == '\\') {
                if (isAtEnd()) {
                    throw error("Unterminated escape sequence");
                }
                char escaped = advance();
                switch (escaped) {
                    case '"' -> value.append('"');
                    case '\\' -> value.append('\\');
                    case 'n' -> value.append('\n');
                    case 'r' -> value.append('\r');
                    case 't' -> value.append('\t');
                    default -> throw error("Unsupported escape sequence '\\\\" + escaped + "'");
                }
            } else {
                value.append(character);
            }
        }
        if (isAtEnd()) {
            throw error("Unterminated string literal");
        }
        advance();
        tokens.add(new Token(TokenType.STRING, source.substring(start, current), value.toString(), location()));
    }

    private boolean match(char expected) {
        if (isAtEnd() || source.charAt(current) != expected) {
            return false;
        }
        advance();
        return true;
    }

    private char peek() {
        return isAtEnd() ? '\0' : source.charAt(current);
    }

    private char peekNext() {
        return current + 1 >= source.length() ? '\0' : source.charAt(current + 1);
    }

    private char advance() {
        char character = source.charAt(current++);
        if (character == '\n') {
            line++;
            column = 1;
        } else {
            column++;
        }
        return character;
    }

    private boolean isAtEnd() {
        return current >= source.length();
    }

    private static boolean isDigit(char character) {
        return character >= '0' && character <= '9';
    }

    private static boolean isIdentifierStart(char character) {
        return character == '_' || character == '$'
                || character >= 'a' && character <= 'z'
                || character >= 'A' && character <= 'Z';
    }

    private static boolean isIdentifierPart(char character) {
        return isIdentifierStart(character) || isDigit(character);
    }

    private SourceLocation location() {
        return new SourceLocation(startLine, startColumn);
    }

    private DiagnosticException error(String message) {
        return new DiagnosticException(message, location());
    }

    private void addToken(TokenType type) {
        tokens.add(new Token(type, source.substring(start, current), null, location()));
    }
}
