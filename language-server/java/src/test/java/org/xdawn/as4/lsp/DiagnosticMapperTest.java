package org.xdawn.as4.lsp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;
import org.eclipse.lsp4j.Diagnostic;
import org.eclipse.lsp4j.DiagnosticSeverity;
import org.junit.jupiter.api.Test;
import org.xdawn.as4.compiler.As4Diagnostic;
import org.xdawn.as4.compiler.SourceLocation;

class DiagnosticMapperTest {
    @Test
    void mapsCompilerLocationsToZeroBasedLspPositions() {
        List<Diagnostic> diagnostics = DiagnosticMapper.toLspDiagnostics("abc\n  print(x);\n", List.of(
                new As4Diagnostic("Undefined variable 'x'", new SourceLocation(2, 4))));

        assertEquals(1, diagnostics.size());
        Diagnostic diagnostic = diagnostics.getFirst();
        assertEquals(1, diagnostic.getRange().getStart().getLine());
        assertEquals(3, diagnostic.getRange().getStart().getCharacter());
        assertEquals(4, diagnostic.getRange().getEnd().getCharacter());
        assertEquals(DiagnosticSeverity.Error, diagnostic.getSeverity());
        assertEquals("Undefined variable 'x'", diagnostic.getMessage());
        assertNotNull(diagnostic.getSource());
    }
}
