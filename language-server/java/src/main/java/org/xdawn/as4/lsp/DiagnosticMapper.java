package org.xdawn.as4.lsp;

import java.util.List;
import org.eclipse.lsp4j.Diagnostic;
import org.eclipse.lsp4j.DiagnosticSeverity;
import org.eclipse.lsp4j.Position;
import org.eclipse.lsp4j.Range;
import org.xdawn.as4.compiler.As4Diagnostic;
import org.xdawn.as4.compiler.SourceLocation;

final class DiagnosticMapper {
    private DiagnosticMapper() {
    }

    static List<Diagnostic> toLspDiagnostics(String source, List<As4Diagnostic> diagnostics) {
        String[] lines = source.split("\\R", -1);
        return diagnostics.stream()
                .map(diagnostic -> toLspDiagnostic(lines, diagnostic))
                .toList();
    }

    private static Diagnostic toLspDiagnostic(String[] lines, As4Diagnostic diagnostic) {
        SourceLocation sourceLocation = diagnostic.location();
        int lineIndex = Math.min(sourceLocation.line() - 1, lines.length - 1);
        int lineLength = lines[lineIndex].length();
        int startCharacter = Math.min(sourceLocation.column() - 1, lineLength);
        int endCharacter = Math.min(startCharacter + 1, lineLength);
        Position start = new Position(lineIndex, startCharacter);
        Position end = new Position(lineIndex, endCharacter);
        Diagnostic lspDiagnostic = new Diagnostic(new Range(start, end), diagnostic.message());
        lspDiagnostic.setSeverity(DiagnosticSeverity.Error);
        lspDiagnostic.setSource("AS4");
        return lspDiagnostic;
    }
}
