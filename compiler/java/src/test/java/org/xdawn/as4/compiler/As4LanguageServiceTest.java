package org.xdawn.as4.compiler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class As4LanguageServiceTest {
    private final As4LanguageService languageService = new As4LanguageService();

    @Test
    void acceptsValidSource() {
        assertTrue(languageService.validate("const answer = 40 + 2; print(answer);").isEmpty());
    }

    @Test
    void returnsSourceLocatedSyntaxAndSemanticDiagnostics() {
        List<As4Diagnostic> syntaxErrors = languageService.validate("print(1");
        assertEquals(1, syntaxErrors.size());
        assertEquals("Expected ')' after print expression", syntaxErrors.getFirst().message());

        List<As4Diagnostic> semanticErrors = languageService.validate("print(missing);");
        assertEquals("Undefined variable 'missing'", semanticErrors.getFirst().message());
        assertEquals(new SourceLocation(1, 7), semanticErrors.getFirst().location());
    }
}
