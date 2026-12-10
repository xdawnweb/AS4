package org.xdawn.as4.compiler;

import java.util.ArrayList;
import java.util.List;

final class Parser {
    private final List<Token> tokens;
    private int current;

    Parser(List<Token> tokens) {
        this.tokens = tokens;
    }

    Ast.Program parse() {
        List<Ast.Statement> statements = new ArrayList<>();
        while (!check(TokenType.EOF)) {
            statements.add(statement());
        }
        return new Ast.Program(statements);
    }

    private Ast.Statement statement() {
        if (match(TokenType.LET, TokenType.CONST)) {
            return variableDeclaration(previous());
        }
        if (match(TokenType.PRINT)) {
            return printStatement(previous());
        }
        throw error(peek(), "Expected a declaration or print statement");
    }

    private Ast.Statement variableDeclaration(Token keyword) {
        Token name = consume(TokenType.IDENTIFIER, "Expected a name after '" + keyword.lexeme() + "'");
        consume(TokenType.EQUAL, "Expected '=' after variable name");
        Ast.Expression initializer = expression();
        consume(TokenType.SEMICOLON, "Expected ';' after variable declaration");
        return new Ast.VariableDeclaration(keyword.type() == TokenType.CONST,
                name.lexeme(), initializer, keyword.location());
    }

    private Ast.Statement printStatement(Token keyword) {
        consume(TokenType.LEFT_PAREN, "Expected '(' after 'print'");
        Ast.Expression expression = expression();
        consume(TokenType.RIGHT_PAREN, "Expected ')' after print expression");
        consume(TokenType.SEMICOLON, "Expected ';' after print statement");
        return new Ast.PrintStatement(expression, keyword.location());
    }

    private Ast.Expression expression() {
        return addition();
    }

    private Ast.Expression addition() {
        Ast.Expression expression = multiplication();
        while (match(TokenType.PLUS, TokenType.MINUS)) {
            Token operator = previous();
            Ast.Expression right = multiplication();
            expression = new Ast.Binary(expression, operator.type(), right, operator.location());
        }
        return expression;
    }

    private Ast.Expression multiplication() {
        Ast.Expression expression = unary();
        while (match(TokenType.STAR, TokenType.SLASH)) {
            Token operator = previous();
            Ast.Expression right = unary();
            expression = new Ast.Binary(expression, operator.type(), right, operator.location());
        }
        return expression;
    }

    private Ast.Expression unary() {
        if (match(TokenType.MINUS)) {
            Token operator = previous();
            return new Ast.Unary(operator.type(), unary(), operator.location());
        }
        return primary();
    }

    private Ast.Expression primary() {
        if (match(TokenType.NUMBER, TokenType.STRING, TokenType.TRUE, TokenType.FALSE)) {
            Token literal = previous();
            Object value = literal.literal();
            return new Ast.Literal(value, literal.location());
        }
        if (match(TokenType.IDENTIFIER)) {
            Token name = previous();
            return new Ast.Variable(name.lexeme(), name.location());
        }
        if (match(TokenType.LEFT_PAREN)) {
            Ast.Expression expression = expression();
            consume(TokenType.RIGHT_PAREN, "Expected ')' after expression");
            return expression;
        }
        throw error(peek(), "Expected an expression");
    }

    private boolean match(TokenType... types) {
        for (TokenType type : types) {
            if (check(type)) {
                advance();
                return true;
            }
        }
        return false;
    }

    private Token consume(TokenType type, String message) {
        if (check(type)) {
            return advance();
        }
        throw error(peek(), message);
    }

    private boolean check(TokenType type) {
        return peek().type() == type;
    }

    private Token advance() {
        if (!check(TokenType.EOF)) {
            current++;
        }
        return previous();
    }

    private Token peek() {
        return tokens.get(current);
    }

    private Token previous() {
        return tokens.get(current - 1);
    }

    private DiagnosticException error(Token token, String message) {
        return new DiagnosticException(message, token.location());
    }
}
