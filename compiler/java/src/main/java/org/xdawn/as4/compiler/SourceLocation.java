package org.xdawn.as4.compiler;

public record SourceLocation(int line, int column) {
    public SourceLocation {
        if (line < 1 || column < 1) {
            throw new IllegalArgumentException("Source positions are one-based");
        }
    }

    @Override
    public String toString() {
        return line + ":" + column;
    }
}
