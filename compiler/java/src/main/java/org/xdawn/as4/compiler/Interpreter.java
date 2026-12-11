package org.xdawn.as4.compiler;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

final class Interpreter {
    private final Map<String, Object> variables = new LinkedHashMap<>();
    private final Consumer<String> output;

    Interpreter(Consumer<String> output) {
        this.output = output;
    }

    void execute(Ast.Program program) {
        Ir.Program ir = new IrOptimizer().optimize(new IrGenerator().generate(program));
        for (Ir.Instruction statement : ir.instructions()) {
            execute(statement);
        }
    }

    private void execute(Ir.Instruction statement) {
        if (statement instanceof Ir.Declare declaration) {
            if (variables.containsKey(declaration.name())) {
                throw new DiagnosticException("Variable '" + declaration.name() + "' is already declared",
                        declaration.location());
            }
            variables.put(declaration.name(), evaluate(declaration.initializer()));
        } else if (statement instanceof Ir.Print print) {
            output.accept(format(evaluate(print.expression())));
        }
    }

    private Object evaluate(Ir.Expression expression) {
        if (expression instanceof Ir.Constant constant) {
            return constant.value();
        }
        if (expression instanceof Ir.Variable variable) {
            if (!variables.containsKey(variable.name())) {
                throw new DiagnosticException("Undefined variable '" + variable.name() + "'",
                        variable.location());
            }
            return variables.get(variable.name());
        }
        if (expression instanceof Ir.Unary unary) {
            return number(evaluate(unary.operand()), unary.location()).negate();
        }
        if (expression instanceof Ir.Binary binary) {
            BigDecimal left = number(evaluate(binary.left()), binary.location());
            BigDecimal right = number(evaluate(binary.right()), binary.location());
            return switch (binary.operator()) {
                case PLUS -> left.add(right);
                case MINUS -> left.subtract(right);
                case STAR -> left.multiply(right);
                case SLASH -> divide(left, right, binary.location());
                default -> throw new IllegalStateException("Unexpected binary operator: " + binary.operator());
            };
        }
        throw new IllegalStateException("Unexpected expression: " + expression.getClass().getName());
    }

    private BigDecimal divide(BigDecimal left, BigDecimal right, SourceLocation location) {
        if (right.compareTo(BigDecimal.ZERO) == 0) {
            throw new DiagnosticException("Division by zero", location);
        }
        return left.divide(right, MathContext.DECIMAL128);
    }

    private BigDecimal number(Object value, SourceLocation location) {
        if (value instanceof BigDecimal number) {
            return number;
        }
        throw new DiagnosticException("Arithmetic operators require numeric values", location);
    }

    private String format(Object value) {
        if (value instanceof BigDecimal number) {
            return number.stripTrailingZeros().toPlainString();
        }
        return String.valueOf(value);
    }
}
