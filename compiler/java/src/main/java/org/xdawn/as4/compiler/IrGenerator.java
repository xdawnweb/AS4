package org.xdawn.as4.compiler;

import java.util.ArrayList;
import java.util.List;

final class IrGenerator {
    Ir.Program generate(Ast.Program program) {
        List<Ir.Instruction> instructions = new ArrayList<>();
        for (Ast.Statement statement : program.statements()) {
            instructions.add(lower(statement));
        }
        return new Ir.Program(instructions);
    }

    private Ir.Instruction lower(Ast.Statement statement) {
        if (statement instanceof Ast.VariableDeclaration declaration) {
            return new Ir.Declare(declaration.constant(), declaration.name(),
                    lower(declaration.initializer()), declaration.location());
        }
        if (statement instanceof Ast.PrintStatement print) {
            return new Ir.Print(lower(print.expression()), print.location());
        }
        throw new IllegalStateException("Unexpected statement: " + statement.getClass().getName());
    }

    private Ir.Expression lower(Ast.Expression expression) {
        if (expression instanceof Ast.Literal literal) {
            return new Ir.Constant(literal.value(), literal.location());
        }
        if (expression instanceof Ast.Variable variable) {
            return new Ir.Variable(variable.name(), variable.location());
        }
        if (expression instanceof Ast.Unary unary) {
            return new Ir.Unary(unary.operator(), lower(unary.operand()), unary.location());
        }
        if (expression instanceof Ast.Binary binary) {
            return new Ir.Binary(lower(binary.left()), binary.operator(),
                    lower(binary.right()), binary.location());
        }
        throw new IllegalStateException("Unexpected expression: " + expression.getClass().getName());
    }
}
