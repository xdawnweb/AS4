package org.xdawn.as4.compiler;

import java.util.List;

public final class Ast {
    private Ast() {
    }

    public record Program(List<Statement> statements) {
        public Program {
            statements = List.copyOf(statements);
        }
    }

    public sealed interface Statement permits VariableDeclaration, PrintStatement {
        SourceLocation location();
    }

    public record VariableDeclaration(
            boolean constant,
            String name,
            Expression initializer,
            SourceLocation location) implements Statement {
    }

    public record PrintStatement(Expression expression, SourceLocation location) implements Statement {
    }

    public sealed interface Expression permits Literal, Variable, Unary, Binary {
        SourceLocation location();
    }

    public record Literal(Object value, SourceLocation location) implements Expression {
    }

    public record Variable(String name, SourceLocation location) implements Expression {
    }

    public record Unary(TokenType operator, Expression operand, SourceLocation location) implements Expression {
    }

    public record Binary(
            Expression left,
            TokenType operator,
            Expression right,
            SourceLocation location) implements Expression {
    }
}
