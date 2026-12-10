package org.xdawn.as4.compiler;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

final class SemanticAnalyzer {
    SemanticModel analyze(Ast.Program program) {
        Map<String, SemanticType> symbolTypes = new LinkedHashMap<>();
        for (Ast.Statement statement : program.statements()) {
            analyze(statement, symbolTypes);
        }
        return new SemanticModel(symbolTypes);
    }

    private void analyze(Ast.Statement statement, Map<String, SemanticType> symbolTypes) {
        if (statement instanceof Ast.VariableDeclaration declaration) {
            if (symbolTypes.containsKey(declaration.name())) {
                throw new DiagnosticException(
                        "Variable '" + declaration.name() + "' is already declared",
                        declaration.location());
            }
            SemanticType type = typeOf(declaration.initializer(), symbolTypes);
            symbolTypes.put(declaration.name(), type);
        } else if (statement instanceof Ast.PrintStatement print) {
            typeOf(print.expression(), symbolTypes);
        }
    }

    private SemanticType typeOf(Ast.Expression expression, Map<String, SemanticType> symbolTypes) {
        if (expression instanceof Ast.Literal literal) {
            return literalType(literal);
        }
        if (expression instanceof Ast.Variable variable) {
            SemanticType type = symbolTypes.get(variable.name());
            if (type == null) {
                throw new DiagnosticException("Undefined variable '" + variable.name() + "'",
                        variable.location());
            }
            return type;
        }
        if (expression instanceof Ast.Unary unary) {
            SemanticType operandType = typeOf(unary.operand(), symbolTypes);
            if (operandType != SemanticType.NUMBER) {
                throw new DiagnosticException(
                        "Unary '-' requires a Number operand; found " + operandType,
                        unary.location());
            }
            return SemanticType.NUMBER;
        }
        if (expression instanceof Ast.Binary binary) {
            SemanticType leftType = typeOf(binary.left(), symbolTypes);
            SemanticType rightType = typeOf(binary.right(), symbolTypes);
            if (leftType != SemanticType.NUMBER || rightType != SemanticType.NUMBER) {
                throw new DiagnosticException(
                        "Operator '" + operatorText(binary.operator())
                                + "' requires Number operands; found " + leftType + " and " + rightType,
                        binary.location());
            }
            return SemanticType.NUMBER;
        }
        throw new IllegalStateException("Unexpected expression: " + expression.getClass().getName());
    }

    private SemanticType literalType(Ast.Literal literal) {
        Object value = literal.value();
        if (value instanceof BigDecimal) {
            return SemanticType.NUMBER;
        }
        if (value instanceof String) {
            return SemanticType.STRING;
        }
        if (value instanceof Boolean) {
            return SemanticType.BOOLEAN;
        }
        throw new IllegalStateException("Unsupported literal value: " + value);
    }

    private String operatorText(TokenType type) {
        return switch (type) {
            case PLUS -> "+";
            case MINUS -> "-";
            case STAR -> "*";
            case SLASH -> "/";
            default -> throw new IllegalStateException("Unexpected operator: " + type);
        };
    }
}
