package org.xdawn.as4.compiler;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.List;

final class IrOptimizer {
    Ir.Program optimize(Ir.Program program) {
        List<Ir.Instruction> instructions = new ArrayList<>();
        for (Ir.Instruction instruction : program.instructions()) {
            if (instruction instanceof Ir.Declare declaration) {
                instructions.add(new Ir.Declare(declaration.constant(), declaration.name(),
                        optimize(declaration.initializer()), declaration.location()));
            } else if (instruction instanceof Ir.Print print) {
                instructions.add(new Ir.Print(optimize(print.expression()), print.location()));
            }
        }
        return new Ir.Program(instructions);
    }

    private Ir.Expression optimize(Ir.Expression expression) {
        if (expression instanceof Ir.Constant || expression instanceof Ir.Variable) {
            return expression;
        }
        if (expression instanceof Ir.Unary unary) {
            Ir.Expression operand = optimize(unary.operand());
            if (operand instanceof Ir.Constant constant && constant.value() instanceof BigDecimal number) {
                return new Ir.Constant(number.negate(), unary.location());
            }
            return new Ir.Unary(unary.operator(), operand, unary.location());
        }
        if (expression instanceof Ir.Binary binary) {
            Ir.Expression left = optimize(binary.left());
            Ir.Expression right = optimize(binary.right());
            if (left instanceof Ir.Constant leftConstant
                    && right instanceof Ir.Constant rightConstant
                    && leftConstant.value() instanceof BigDecimal leftNumber
                    && rightConstant.value() instanceof BigDecimal rightNumber) {
                BigDecimal value = fold(binary.operator(), leftNumber, rightNumber);
                if (value != null) {
                    return new Ir.Constant(value, binary.location());
                }
            }
            return new Ir.Binary(left, binary.operator(), right, binary.location());
        }
        throw new IllegalStateException("Unexpected IR expression: " + expression.getClass().getName());
    }

    private BigDecimal fold(TokenType operator, BigDecimal left, BigDecimal right) {
        return switch (operator) {
            case PLUS -> left.add(right);
            case MINUS -> left.subtract(right);
            case STAR -> left.multiply(right);
            case SLASH -> right.compareTo(BigDecimal.ZERO) == 0
                    ? null
                    : left.divide(right, MathContext.DECIMAL128);
            default -> throw new IllegalStateException("Unexpected arithmetic operator: " + operator);
        };
    }
}
