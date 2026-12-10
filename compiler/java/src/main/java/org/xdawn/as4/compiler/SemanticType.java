package org.xdawn.as4.compiler;

enum SemanticType {
    NUMBER,
    STRING,
    BOOLEAN;

    @Override
    public String toString() {
        return switch (this) {
            case NUMBER -> "Number";
            case STRING -> "String";
            case BOOLEAN -> "Boolean";
        };
    }
}
