package org.xdawn.as4.compiler;

import java.util.List;

public final class As4LanguageService {
    public List<As4Diagnostic> validate(String source) {
        try {
            Ast.Program program = new Parser(new Lexer(source).scanTokens()).parse();
            new SemanticAnalyzer().analyze(program);
            return List.of();
        } catch (DiagnosticException exception) {
            return List.of(new As4Diagnostic(exception.getMessage(), exception.location()));
        }
    }
}
