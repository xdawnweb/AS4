package org.xdawn.as4.compiler;

import java.util.Objects;

public record As4Diagnostic(String message, SourceLocation location) {
    public As4Diagnostic {
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(location, "location");
    }
}
