package org.xdawn.as4.compiler;

import java.util.List;

final class Ir {
    private Ir() {
    }

    record Program(List<Instruction> instructions) {
        Program {
            instructions = List.copyOf(instructions);
        }
    }

    sealed interface Instruction permits Declare, Print {
        SourceLocation location();
    }

    record Declare(
            boolean constant,
            String name,
            Expression initializer,
            SourceLocation location) implements Instruction {
    }

    record Print(Expression expression, SourceLocation location) implements Instruction {
    }

    sealed interface Expression permits Constant, Variable, Unary, Binary {
        SourceLocation location();
    }

    record Constant(Object value, SourceLocation location) implements Expression {
    }

    record Variable(String name, SourceLocation location) implements Expression {
    }

    record Unary(TokenType operator, Expression operand, SourceLocation location) implements Expression {
    }

    record Binary(
            Expression left,
            TokenType operator,
            Expression right,
            SourceLocation location) implements Expression {
    }
}
