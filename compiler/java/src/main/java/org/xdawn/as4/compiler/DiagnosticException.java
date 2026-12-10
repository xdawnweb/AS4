package org.xdawn.as4.compiler;

public final class DiagnosticException extends RuntimeException {
    private final SourceLocation location;

    public DiagnosticException(String message, SourceLocation location) {
        super(message);
        this.location = location;
    }

    public SourceLocation location() {
        return location;
    }
}
