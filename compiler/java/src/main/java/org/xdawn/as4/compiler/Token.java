package org.xdawn.as4.compiler;

record Token(TokenType type, String lexeme, Object literal, SourceLocation location) {
}
