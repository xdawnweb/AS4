package org.xdawn.as4.compiler;

import java.math.BigDecimal;

final class As4ToHaxeSource {
    String generate(Ast.Program program) {
        StringBuilder source = new StringBuilder("class AS4Program {\n  static function main():Void {\n");
        for (Ast.Statement statement : program.statements()) {
            if (statement instanceof Ast.VariableDeclaration declaration) {
                source.append("    ")
                        .append(declaration.constant() ? "final " : "var ")
                        .append(variableName(declaration.name()))
                        .append(" = ")
                        .append(expression(declaration.initializer()))
                        .append(";\n");
            } else if (statement instanceof Ast.PrintStatement print) {
                source.append("    trace(")
                        .append(expression(print.expression()))
                        .append(");\n");
            }
        }
        return source.append("  }\n}\n").toString();
    }

    private String expression(Ast.Expression expression) {
        if (expression instanceof Ast.Literal literal) {
            return literal(literal.value());
        }
        if (expression instanceof Ast.Variable variable) {
            return variableName(variable.name());
        }
        if (expression instanceof Ast.Unary unary) {
            return "(-" + expression(unary.operand()) + ")";
        }
        if (expression instanceof Ast.Binary binary) {
            return "(" + expression(binary.left()) + " " + operator(binary.operator()) + " "
                    + expression(binary.right()) + ")";
        }
        throw new IllegalStateException("Unsupported AS4 expression: " + expression.getClass().getName());
    }

    private String literal(Object value) {
        if (value instanceof BigDecimal number) {
            return number.toPlainString();
        }
        if (value instanceof String text) {
            return quote(text);
        }
        if (value instanceof Boolean bool) {
            return bool.toString();
        }
        throw new IllegalArgumentException("Unsupported AS4 literal: " + value);
    }

    private String quote(String text) {
        StringBuilder escaped = new StringBuilder("\"");
        for (int index = 0; index < text.length(); index++) {
            char character = text.charAt(index);
            switch (character) {
                case '"' -> escaped.append("\\\"");
                case '\\' -> escaped.append("\\\\");
                case '\n' -> escaped.append("\\n");
                case '\r' -> escaped.append("\\r");
                case '\t' -> escaped.append("\\t");
                default -> {
                    if (character < 0x20) {
                        escaped.append(String.format("\\u%04x", (int) character));
                    } else {
                        escaped.append(character);
                    }
                }
            }
        }
        return escaped.append('"').toString();
    }

    private String variableName(String name) {
        return "as4_" + name;
    }

    private String operator(TokenType operator) {
        return switch (operator) {
            case PLUS -> "+";
            case MINUS -> "-";
            case STAR -> "*";
            case SLASH -> "/";
            default -> throw new IllegalArgumentException("Unsupported AS4 operator: " + operator);
        };
    }
}
